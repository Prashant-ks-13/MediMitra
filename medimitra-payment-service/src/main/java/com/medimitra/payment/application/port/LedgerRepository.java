package com.medimitra.payment.application.port;

import com.medimitra.payment.domain.LedgerEntry;
import java.util.Optional;

/** Port the application layer depends on; {@code infrastructure.persistence} provides the JPA adapter. */
public interface LedgerRepository {

    /** The current tip of the hash chain, or empty if no entry has ever been recorded. */
    Optional<String> findLastHash();

    void save(LedgerEntry entry);
}
