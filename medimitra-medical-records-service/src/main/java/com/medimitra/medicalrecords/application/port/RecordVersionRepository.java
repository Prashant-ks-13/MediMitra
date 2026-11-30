package com.medimitra.medicalrecords.application.port;

import com.medimitra.medicalrecords.domain.RecordVersion;

/** Port the application layer depends on; {@code infrastructure.persistence} provides the JPA adapter. No read method yet — nothing queries version history today. */
public interface RecordVersionRepository {
    void save(RecordVersion version);
}
