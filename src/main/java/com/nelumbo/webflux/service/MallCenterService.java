package com.nelumbo.webflux.service;

import com.nelumbo.webflux.constant.ErrorConstants;
import com.nelumbo.webflux.dto.request.MallCenterRequest;
import com.nelumbo.webflux.dto.response.MallCenterResponse;
import com.nelumbo.webflux.entity.MallCenter;
import com.nelumbo.webflux.exception.exceptions.MallCenterNotFoundException;
import com.nelumbo.webflux.mapper.MallCenterMapper;
import com.nelumbo.webflux.repository.MallCenterRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class MallCenterService {
    private final MallCenterRepository mallCenterRepository;
    private final MallCenterMapper mallCenterMapper;
    private final UserService userService;

    public Flux<MallCenterResponse> getAll() {
        return mallCenterRepository.findAll().map(mallCenterMapper::toResponse);
    }

    public Mono<MallCenterResponse> getById(String id) {
        return mallCenterRepository.findById(id)
                .switchIfEmpty(Mono.error(new MallCenterNotFoundException(ErrorConstants.MALL_CENTER_NOT_FOUND)))
                .map(mallCenterMapper::toResponse);
    }

    public Mono<MallCenterResponse> createMallCenter(MallCenterRequest mallCenterRequest) {
        return userService.getById(mallCenterRequest.getUserId())
                .flatMap(user -> {
                    MallCenter mallCenter = new MallCenter(
                            mallCenterRequest.getName(),
                            mallCenterRequest.getAddress(),
                            Long.parseLong(mallCenterRequest.getCapacityLocals().toUpperCase().replace("L", "")),
                            mallCenterRequest.getUserId()
                    );
                    return mallCenterRepository.save(mallCenter)
                            .map(mallCenterMapper::toResponse);
                });
    }

    public Mono<MallCenterResponse> updateMallCenter(String id, MallCenterRequest mallCenterRequest) {
        return mallCenterRepository.findById(id)
                .map(MallCenter::setAsNotNew)
                .switchIfEmpty(Mono.error(new MallCenterNotFoundException(ErrorConstants.MALL_CENTER_NOT_FOUND)))
                .flatMap(existingMall -> userService.getById(mallCenterRequest.getUserId())
                        .flatMap(user -> {
                            existingMall.setName(mallCenterRequest.getName());
                            existingMall.setAddress(mallCenterRequest.getAddress());
                            existingMall.setCapacityLocals(Long.parseLong(mallCenterRequest.getCapacityLocals().toUpperCase().replace("L", "")));
                            existingMall.setUserId(mallCenterRequest.getUserId());
                            return mallCenterRepository.save(existingMall);
                        }))
                .map(mallCenterMapper::toResponse);
    }

    public Mono<Void> deleteMallCenter(String id) {
        return mallCenterRepository.findById(id)
                .switchIfEmpty(Mono.error(new MallCenterNotFoundException(ErrorConstants.MALL_CENTER_NOT_FOUND)))
                .flatMap(mallCenterRepository::delete);
    }
}
