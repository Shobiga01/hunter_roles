package com.hunter.service;

import com.hunter.dto.CreateIcpRequest;
import com.hunter.dto.IcpResponse;
import com.hunter.dto.UpdateIcpRequest;
import com.hunter.entity.Icp;
import com.hunter.exception.BadRequestException;
import com.hunter.exception.ResourceNotFoundException;
import com.hunter.repository.CompanyRepository;
import com.hunter.repository.IcpRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class IcpService {

    private final IcpRepository icpRepository;
    private final CompanyRepository companyRepository;

    public IcpService(IcpRepository icpRepository, CompanyRepository companyRepository) {
        this.icpRepository = icpRepository;
        this.companyRepository = companyRepository;
    }

    @Transactional
    public IcpResponse createIcp(Integer workspaceId, CreateIcpRequest request) {
        ensureWorkspaceExists(workspaceId);
        validateSizeRange(request.getMinSize(), request.getMaxSize());

        Icp icp = new Icp();
        icp.setCompanyId(workspaceId);
        icp.setName(request.getName().trim());
        icp.setDescription(request.getDescription());
        icp.setIndustries(request.getIndustries());
        icp.setHqCountries(request.getHqCountries());
        icp.setMinSize(request.getMinSize());
        icp.setMaxSize(request.getMaxSize());

        return IcpResponse.from(icpRepository.save(icp));
    }

    @Transactional(readOnly = true)
    public List<IcpResponse> getAllIcps(Integer workspaceId) {
        ensureWorkspaceExists(workspaceId);
        return icpRepository.findAllByCompanyId(workspaceId)
                .stream()
                .map(IcpResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public IcpResponse getIcpById(Integer workspaceId, Integer icpId) {
        return IcpResponse.from(findIcpInWorkspace(workspaceId, icpId));
    }

    @Transactional
    public IcpResponse updateIcp(Integer workspaceId, Integer icpId, UpdateIcpRequest request) {
        Icp icp = findIcpInWorkspace(workspaceId, icpId);

        if (request.getName() != null) {
            if (request.getName().isBlank()) {
                throw new BadRequestException("ICP name cannot be blank");
            }
            icp.setName(request.getName().trim());
        }
        if (request.getDescription() != null) {
            icp.setDescription(request.getDescription());
        }
        if (request.getIndustries() != null) {
            icp.setIndustries(request.getIndustries());
        }
        if (request.getHqCountries() != null) {
            icp.setHqCountries(request.getHqCountries());
        }

        Integer newMin = request.getMinSize() != null ? request.getMinSize() : icp.getMinSize();
        Integer newMax = request.getMaxSize() != null ? request.getMaxSize() : icp.getMaxSize();
        validateSizeRange(newMin, newMax);

        icp.setMinSize(newMin);
        icp.setMaxSize(newMax);

        return IcpResponse.from(icpRepository.save(icp));
    }

    @Transactional
    public void deleteIcp(Integer workspaceId, Integer icpId) {
        Icp icp = findIcpInWorkspace(workspaceId, icpId);
        icpRepository.delete(icp);
    }

    private void ensureWorkspaceExists(Integer workspaceId) {
        if (!companyRepository.existsById(workspaceId)) {
            throw new ResourceNotFoundException("Workspace not found: " + workspaceId);
        }
    }

    private Icp findIcpInWorkspace(Integer workspaceId, Integer icpId) {
        return icpRepository.findByIdAndCompanyId(icpId, workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "ICP " + icpId + " not found in workspace " + workspaceId));
    }

    private void validateSizeRange(Integer minSize, Integer maxSize) {
        if (minSize != null && maxSize != null && minSize > maxSize) {
            throw new BadRequestException("minSize must be less than or equal to maxSize");
        }
    }
}
