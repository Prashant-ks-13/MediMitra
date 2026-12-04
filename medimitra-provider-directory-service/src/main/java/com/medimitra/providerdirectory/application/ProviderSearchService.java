package com.medimitra.providerdirectory.application;

import com.medimitra.common.contracts.PageResponse;
import com.medimitra.providerdirectory.application.port.DoctorCard;
import com.medimitra.providerdirectory.application.port.DoctorSearchQuery;
import com.medimitra.providerdirectory.application.port.LabCard;
import com.medimitra.providerdirectory.application.port.LabSearchQuery;
import com.medimitra.providerdirectory.application.port.SearchIndexPort;

/** README section 11.8's {@code ProviderSearchService} — a thin pass-through to {@link SearchIndexPort}, so callers never know which index implementation answers them. */
public class ProviderSearchService {

    private final SearchIndexPort index;

    public ProviderSearchService(SearchIndexPort index) {
        this.index = index;
    }

    public PageResponse<DoctorCard> searchDoctors(DoctorSearchQuery query) {
        return index.searchDoctors(query);
    }

    public PageResponse<LabCard> searchLabs(LabSearchQuery query) {
        return index.searchLabs(query);
    }
}
