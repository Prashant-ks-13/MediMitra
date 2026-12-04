package com.medimitra.providerdirectory.application.port;

import com.medimitra.providerdirectory.domain.Doctor;
import java.util.Optional;
import java.util.UUID;

public interface DoctorRepository {

    boolean existsById(UUID id);

    Optional<Doctor> findById(UUID id);

    void save(Doctor doctor);
}
