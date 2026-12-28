package com.xsdq.polaris.infrastructure.query;

import com.xsdq.polaris.application.audit.dto.LoginLogDetailDTO;
import com.xsdq.polaris.application.audit.dto.LoginLogSummaryDTO;
import com.xsdq.polaris.application.audit.port.LoginLogReader;
import com.xsdq.polaris.application.audit.query.AuditQuery;
import com.xsdq.polaris.infrastructure.mapper.LoginLogMapper;

import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class LoginLogReaderImpl implements LoginLogReader {
    private final LoginLogMapper mapper;

    public LoginLogReaderImpl(LoginLogMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public List<LoginLogSummaryDTO> list(AuditQuery query) {
        return mapper.list(query);
    }

    @Override
    public long count(AuditQuery query) {
        return mapper.count(query);
    }

    @Override
    public LoginLogDetailDTO detail(long id) {
        return mapper.detail(id);
    }
}
