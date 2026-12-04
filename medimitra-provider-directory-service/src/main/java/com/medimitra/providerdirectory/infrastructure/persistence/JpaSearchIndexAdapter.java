package com.medimitra.providerdirectory.infrastructure.persistence;

import com.medimitra.common.contracts.PageResponse;
import com.medimitra.providerdirectory.application.port.DoctorCard;
import com.medimitra.providerdirectory.application.port.DoctorSearchQuery;
import com.medimitra.providerdirectory.application.port.LabCard;
import com.medimitra.providerdirectory.application.port.LabSearchQuery;
import com.medimitra.providerdirectory.application.port.SearchIndexPort;
import com.medimitra.providerdirectory.domain.VerificationStatus;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;

/**
 * Default, plain-SQL implementation of {@link SearchIndexPort} — no Elasticsearch in this dev
 * environment to build/test a real adapter against (same shape as the gateway's in-memory
 * {@code GatewayRateLimiter} standing in for Redis). City filtering for doctors has to go through
 * their {@code clinicIds} (doctors have no city of their own — see {@code Clinic}'s Javadoc), so
 * it's done in memory here rather than as a single query; fine for a placeholder, not how a real
 * search index would do it.
 */
@Repository
public class JpaSearchIndexAdapter implements SearchIndexPort {

    private final DoctorJpaRepository doctorJpaRepository;
    private final ClinicJpaRepository clinicJpaRepository;
    private final LabJpaRepository labJpaRepository;

    public JpaSearchIndexAdapter(DoctorJpaRepository doctorJpaRepository, ClinicJpaRepository clinicJpaRepository, LabJpaRepository labJpaRepository) {
        this.doctorJpaRepository = doctorJpaRepository;
        this.clinicJpaRepository = clinicJpaRepository;
        this.labJpaRepository = labJpaRepository;
    }

    @Override
    public PageResponse<DoctorCard> searchDoctors(DoctorSearchQuery query) {
        List<DoctorJpaEntity> candidates = query.specialty() == null
                ? doctorJpaRepository.findByStatus(VerificationStatus.VERIFIED.name())
                : doctorJpaRepository.findByStatusAndSpecialtiesContaining(VerificationStatus.VERIFIED.name(), query.specialty());

        Set<UUID> clinicIdsInCity = query.city() == null
                ? null
                : clinicJpaRepository.findByCity(query.city()).stream().map(ClinicJpaEntity::getId).collect(Collectors.toSet());

        List<DoctorCard> matches = candidates
                .stream()
                .filter(doctor -> clinicIdsInCity == null || !Collections.disjoint(doctor.getClinicIds(), clinicIdsInCity))
                .map(doctor -> new DoctorCard(doctor.getId(), doctor.getSpecialties(), doctor.getLanguages()))
                .toList();
        return paginate(matches, query.page(), query.size());
    }

    @Override
    public PageResponse<LabCard> searchLabs(LabSearchQuery query) {
        List<LabJpaEntity> candidates = query.city() == null ? labJpaRepository.findAll() : labJpaRepository.findByCity(query.city());
        List<LabCard> matches = candidates.stream().map(lab -> new LabCard(lab.getId(), lab.getName(), lab.getCity(), lab.isHomeCollection())).toList();
        return paginate(matches, query.page(), query.size());
    }

    private static <T> PageResponse<T> paginate(List<T> all, int page, int size) {
        int from = Math.min(page * size, all.size());
        int to = Math.min(from + size, all.size());
        return PageResponse.of(all.subList(from, to), page, size, all.size());
    }
}
