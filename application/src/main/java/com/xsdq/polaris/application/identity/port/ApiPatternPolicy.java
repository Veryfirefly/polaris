package com.xsdq.polaris.application.identity.port;

import com.xsdq.polaris.domain.identity.model.resource.BackendURI;

import java.util.Collection;

public interface ApiPatternPolicy {
  void validate(BackendURI candidate, Collection<BackendURI> existing);
}
