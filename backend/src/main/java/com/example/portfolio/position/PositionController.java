package com.example.portfolio.position;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/positions")
public class PositionController {

    private final PositionService positionService;

    public PositionController(PositionService positionService) {
        this.positionService = positionService;
    }

    @GetMapping
    public List<TargetPosition> list() {
        return positionService.list();
    }

    @PutMapping
    public List<TargetPosition> replaceAll(@Valid @RequestBody PositionListRequest request) {
        return positionService.replaceAll(request);
    }
}
