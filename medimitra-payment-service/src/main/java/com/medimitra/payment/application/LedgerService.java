package com.medimitra.payment.application;

import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.IdGenerator;
import com.medimitra.payment.application.port.LedgerRepository;
import com.medimitra.payment.domain.LedgerEntry;
import java.time.Instant;
import org.springframework.transaction.annotation.Transactional;

/**
 * README section 10.9/11.11's {@code LedgerService}: every capture or refund is recorded as one
 * balanced debit/credit pair, each chained onto the current tip of the hash chain — tampering with
 * any past entry breaks every hash recorded after it.
 */
public class LedgerService {

    private final LedgerRepository repository;
    private final ClockProvider clockProvider;
    private final IdGenerator idGenerator;

    public LedgerService(LedgerRepository repository, ClockProvider clockProvider, IdGenerator idGenerator) {
        this.repository = repository;
        this.clockProvider = clockProvider;
        this.idGenerator = idGenerator;
    }

    @Transactional
    public void record(LedgerTransaction transaction) {
        Instant now = clockProvider.now();
        String prevHash = repository.findLastHash().orElse("GENESIS");
        LedgerEntry debit = LedgerEntry.create(
                idGenerator.newId(), transaction.debitAccount(), transaction.amountMinor(), 0, transaction.currency(),
                transaction.referenceId(), transaction.referenceType(), prevHash, now);
        repository.save(debit);
        LedgerEntry credit = LedgerEntry.create(
                idGenerator.newId(), transaction.creditAccount(), 0, transaction.amountMinor(), transaction.currency(),
                transaction.referenceId(), transaction.referenceType(), debit.hash(), now);
        repository.save(credit);
    }
}
