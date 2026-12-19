package com.ops.controller;
import com.ops.dto.*;
import com.ops.service.IngestionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/v1/events")
@CrossOrigin(origins = "*")
@Validated
public class EventController {
    private final IngestionService ingestion;
    public EventController(IngestionService ingestion) { this.ingestion = ingestion; }
    @PostMapping("/batch")
    public BatchResult batch(@RequestBody @NotEmpty List<@NotNull @Valid EventRequest> events) {
        return ingestion.ingest(events);
    }
}
