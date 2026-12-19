package com.ops.service;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.*;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.slf4j.*;
import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
@Component
public class StreamSubscriptions {
    private static final Logger log = LoggerFactory.getLogger(StreamSubscriptions.class);
    private final Set<SseEmitter> clients = ConcurrentHashMap.newKeySet();
    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(0L);
        clients.add(emitter);
        emitter.onCompletion(() -> clients.remove(emitter));
        emitter.onTimeout(() -> clients.remove(emitter));
        emitter.onError(error -> clients.remove(emitter));
        try { emitter.send(SseEmitter.event().comment("connected")); }
        catch (IOException | IllegalStateException e) { clients.remove(emitter); emitter.complete(); }
        return emitter;
    }
    @Async("streamExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onUpdate(LiveUpdates.Update update) {
        for (SseEmitter client : clients) {
            try { client.send(SseEmitter.event().name(update.type()).data(update)); }
            catch (IOException | IllegalStateException e) { discard(client); }
        }
    }
    @Scheduled(fixedDelay = 15000)
    public void heartbeat() {
        for (SseEmitter client : clients) {
            try { client.send(SseEmitter.event().comment("heartbeat")); }
            catch (IOException | IllegalStateException e) { discard(client); }
        }
    }
    private void discard(SseEmitter client) {
        clients.remove(client);
        try { client.complete(); } catch (IllegalStateException e) { log.debug("Stream already closed", e); }
    }
}
