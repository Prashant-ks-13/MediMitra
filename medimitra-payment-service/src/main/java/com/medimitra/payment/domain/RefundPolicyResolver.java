package com.medimitra.payment.domain;

import java.util.Map;

/** README section 10.7's {@code RefundPolicyResolver}. */
public class RefundPolicyResolver {

    private final Map<RefundReason, RefundPolicy> policies;

    public RefundPolicyResolver(Map<RefundReason, RefundPolicy> policies) {
        this.policies = Map.copyOf(policies);
    }

    public RefundPolicy resolve(RefundReason reason) {
        RefundPolicy policy = policies.get(reason);
        if (policy == null) {
            throw new IllegalStateException("no RefundPolicy registered for reason " + reason);
        }
        return policy;
    }
}
