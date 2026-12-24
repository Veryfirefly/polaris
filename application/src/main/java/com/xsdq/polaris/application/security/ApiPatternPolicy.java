package com.xsdq.polaris.application.security;

import com.xsdq.polaris.domain.model.resource.BackendURI;

import java.util.Collection;

public interface ApiPatternPolicy {
  void validate(BackendURI candidate, Collection<BackendURI> existing);
}
