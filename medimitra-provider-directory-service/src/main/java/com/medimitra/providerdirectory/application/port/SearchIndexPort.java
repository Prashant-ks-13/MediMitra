package com.medimitra.providerdirectory.application.port;

import com.medimitra.common.contracts.PageResponse;

/**
 * README section 11.8's {@code SearchIndexPort} — the LLD shows a generic
 * {@code query(SearchQuery) Page}/{@code upsert(IndexDocument) void} pair, matching how a real
 * Elasticsearch index would be queried; kept typed here instead since there is currently only one
 * implementation ({@code JpaSearchIndexAdapter}, plain SQL) and no second shape to abstract over
 * yet (a real {@code ElasticsearchAdapter} is deferred until a live cluster exists to test
 * against — see the branch's scoping decision). Revisit the generic shape if/when that adapter
 * is actually built.
 */
public interface SearchIndexPort {

    PageResponse<DoctorCard> searchDoctors(DoctorSearchQuery query);

    PageResponse<LabCard> searchLabs(LabSearchQuery query);
}
