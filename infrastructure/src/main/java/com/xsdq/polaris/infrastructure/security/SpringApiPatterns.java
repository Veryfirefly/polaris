package com.xsdq.polaris.infrastructure.security;

import com.xsdq.polaris.application.identity.port.ApiPatternPolicy;
import com.xsdq.polaris.domain.identity.model.resource.BackendURI;
import org.springframework.stereotype.Component;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

import java.util.Collection;

@Component
public class SpringApiPatterns implements ApiPatternPolicy {
  static PathPattern parse(String path) {
    return PathPatternParser.defaultInstance.parse(path);
  }

  @Override
  public void validate(BackendURI candidate, Collection<BackendURI> existing) {
    if (!candidate.path().startsWith("/api/") || candidate.path().startsWith("/api/auth/")
        || candidate.path().equals("/api/user"))
      throw new IllegalArgumentException("请填写 /api/ 下的业务接口路径");
    PathPattern pattern = parse(candidate.path());
    for (BackendURI rule : existing) {
      if (candidate.overlaps(rule) && PathPattern.SPECIFICITY_COMPARATOR.compare(pattern, parse(rule.path())) == 0)
        throw new IllegalArgumentException("接口重复或匹配优先级存在歧义: " + rule.method() + " " + rule.path());
    }
  }
}
