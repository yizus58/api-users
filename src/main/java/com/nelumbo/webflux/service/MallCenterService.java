package com.nelumbo.webflux.service;

import com.nelumbo.webflux.dto.MallCenterResponse;
import com.nelumbo.webflux.mapper.MallCenterMapper;
import com.nelumbo.webflux.repository.MallCenterRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
@RequiredArgsConstructor
public class MallCenterService {
    private final MallCenterRepository mallCenterRepository;
    private final MallCenterMapper mallCenterMapper;

    public Flux< MallCenterResponse > getAll() {
        return mallCenterRepository.findAll().map(mallCenterMapper::toDto);
    }

}
