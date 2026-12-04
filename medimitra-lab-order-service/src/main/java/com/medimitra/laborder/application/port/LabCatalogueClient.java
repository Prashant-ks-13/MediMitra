package com.medimitra.laborder.application.port;

import java.util.List;
import java.util.UUID;

/** Calls Provider Directory's own public API ({@code GET /lab-tests?labId=}) — never its database (README section 11.10's {@code LabCatalogueClient}). */
public interface LabCatalogueClient {

    List<LabCatalogueItem> findCatalogue(UUID labId);
}
