package com.ops.controller;
import com.ops.service.StreamSubscriptions;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
@RestController
@RequestMapping("/api/v1")
@CrossOrigin(origins = "*")
public class StreamController {
    private final StreamSubscriptions subscriptions;
    public StreamController(StreamSubscriptions subscriptions) { this.subscriptions = subscriptions; }
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() { return subscriptions.subscribe(); }
}
