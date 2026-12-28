package com.xsdq.polaris.infrastructure.query;

import com.xsdq.polaris.application.audit.dto.OperationLogDetailDTO;
import com.xsdq.polaris.application.audit.dto.OperationLogSummaryDTO;
import com.xsdq.polaris.application.audit.port.OperationLogReader;
import com.xsdq.polaris.application.audit.query.AuditQuery;
import com.xsdq.polaris.infrastructure.mapper.OperationLogMapper;

import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class OperationLogReaderImpl implements OperationLogReader {
    private final OperationLogMapper mapper;

    public OperationLogReaderImpl(OperationLogMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public List<OperationLogSummaryDTO> list(AuditQuery query) {
        return mapper.list(query);
    }

    @Override
    public long count(AuditQuery query) {
        return mapper.count(query);
    }

    @Override
    public OperationLogDetailDTO detail(long id) {
        return mapper.detail(id);
    }
}
