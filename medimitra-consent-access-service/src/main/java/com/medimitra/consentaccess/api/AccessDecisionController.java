package com.medimitra.consentaccess.api;

import com.medimitra.consentaccess.application.AccessDecisionService;
import com.medimitra.consentaccess.domain.AccessDecision;
import com.medimitra.consentaccess.domain.ConsentAction;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code /api/v1/access/check} — matches {@code common-security}'s already-merged
 * {@code RestConsentClient} exactly: {@code GET ?actorId=&patientId=&action=} returning
 * {@code {"allowed": boolean}}. An unrecognized {@code action} string fails closed (denied)
 * rather than erroring, since callers only expect a boolean back, never an exception.
 */
@RestController
@RequestMapping("/api/v1/access")
public class AccessDecisionController {

    private final AccessDecisionService service;

    public AccessDecisionController(AccessDecisionService service) {
        this.service = service;
    }

    @GetMapping("/check")
    public AccessCheckResponse check(@RequestParam UUID actorId, @RequestParam UUID patientId, @RequestParam String action) {
        ConsentAction parsedAction;
        try {
            parsedAction = ConsentAction.valueOf(action);
        } catch (IllegalArgumentException e) {
            return new AccessCheckResponse(false);
        }
        AccessDecision decision = service.decide(actorId, patientId, parsedAction);
        return new AccessCheckResponse(decision.allowed());
    }
}
