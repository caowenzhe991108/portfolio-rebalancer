package com.example.portfolio.rebalance;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/rebalance")
public class RebalanceController {

    private final RebalanceService rebalanceService;

    public RebalanceController(RebalanceService rebalanceService) {
        this.rebalanceService = rebalanceService;
    }

    @PostMapping("/calculate")
    public RebalanceResponse calculate(@Valid @RequestBody RebalanceRequest request) {
        return rebalanceService.calculate(request);
    }

    @GetMapping("/records")
    public List<RebalanceRecordResponse> records() {
        return rebalanceService.listRecords();
    }

    @GetMapping("/records/{id}")
    public RebalanceRecordResponse record(@PathVariable Long id) {
        return rebalanceService.getRecord(id);
    }

    @DeleteMapping("/records/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        rebalanceService.deleteRecord(id);
    }
}
