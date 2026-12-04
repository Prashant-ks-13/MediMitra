package com.medimitra.providerdirectory.api;

import com.medimitra.providerdirectory.application.LabTestItemService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** {@code /api/v1/lab-tests} — {@code POST}/{@code .../panels} are {@code ADMIN}-only (checked inside {@link LabTestItemService}); {@code GET} is open to any authenticated caller. */
@RestController
@RequestMapping("/api/v1/lab-tests")
public class LabTestItemController {

    private final LabTestItemService service;

    public LabTestItemController(LabTestItemService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LabTestItemResponse addTest(@Valid @RequestBody CreateLabTestRequest request) {
        return LabTestItemResponse.from(service.addTest(request.labId(), request.code(), request.name(), request.amountMinor(), request.currency()));
    }

    @PostMapping("/panels")
    @ResponseStatus(HttpStatus.CREATED)
    public LabTestItemResponse addPanel(@Valid @RequestBody CreateLabPanelRequest request) {
        return LabTestItemResponse.from(service.addPanel(
                request.labId(), request.code(), request.name(), request.testCodes(), request.discountMinor(), request.currency()));
    }

    @GetMapping
    public List<LabTestItemResponse> listForLab(@RequestParam UUID labId) {
        return service.listForLab(labId).stream().map(LabTestItemResponse::from).toList();
    }
}
