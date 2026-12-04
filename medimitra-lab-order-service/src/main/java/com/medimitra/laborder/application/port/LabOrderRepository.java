package com.medimitra.laborder.application.port;

import com.medimitra.laborder.domain.LabOrder;
import java.util.Optional;
import java.util.UUID;

public interface LabOrderRepository {

    Optional<LabOrder> findById(UUID id);

    void save(LabOrder labOrder);
}
