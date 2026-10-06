package com.cloudstalls.market.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.exception.BizException;
import com.cloudstalls.market.dto.CertificateRequest;
import com.cloudstalls.market.entity.StallCertificate;
import com.cloudstalls.market.mapper.StallCertificateMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * 证照台账：到期前 30 天标记"即将到期"，过期标记"已过期"
 */
@Service
@RequiredArgsConstructor
public class CertificateService {

    private final StallCertificateMapper certificateMapper;
    private final StallService stallService;

    public List<StallCertificate> listByStall(Long stallId) {
        return certificateMapper.selectList(Wrappers.<StallCertificate>lambdaQuery()
                .eq(StallCertificate::getStallId, stallId)
                .orderByAsc(StallCertificate::getCertType));
    }

    @Transactional(rollbackFor = Exception.class)
    public Long save(Long stallId, CertificateRequest request) {
        stallService.require(stallId);
        StallCertificate existing = certificateMapper.selectOne(Wrappers.<StallCertificate>lambdaQuery()
                .eq(StallCertificate::getStallId, stallId)
                .eq(StallCertificate::getCertType, request.getCertType())
                .last("LIMIT 1"));
        if (existing != null) {
            apply(existing, request);
            certificateMapper.updateById(existing);
            return existing.getId();
        }
        StallCertificate certificate = new StallCertificate();
        certificate.setStallId(stallId);
        apply(certificate, request);
        certificateMapper.insert(certificate);
        return certificate.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, CertificateRequest request) {
        StallCertificate certificate = certificateMapper.selectById(id);
        if (certificate == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "证照不存在");
        }
        apply(certificate, request);
        certificateMapper.updateById(certificate);
    }

    private void apply(StallCertificate certificate, CertificateRequest request) {
        certificate.setCertType(request.getCertType());
        certificate.setCertNo(request.getCertNo());
        certificate.setFileUrl(request.getFileUrl());
        certificate.setExpireDate(request.getExpireDate());
        certificate.setStatus(calcStatus(request.getExpireDate()));
    }

    private int calcStatus(LocalDate expireDate) {
        if (expireDate == null) {
            return 1;
        }
        LocalDate today = LocalDate.now();
        if (expireDate.isBefore(today)) {
            return 3;
        }
        if (expireDate.isBefore(today.plusDays(30))) {
            return 2;
        }
        return 1;
    }
}