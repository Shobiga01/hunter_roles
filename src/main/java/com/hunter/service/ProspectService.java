package com.hunter.service;

import com.hunter.dto.CreateProspectRequest;
import com.hunter.dto.ProspectResponse;
import com.hunter.dto.UpdateProspectRequest;
import com.hunter.entity.Account;
import com.hunter.entity.IcpAccount;
import com.hunter.entity.IcpAccountId;
import com.hunter.exception.BadRequestException;
import com.hunter.exception.ResourceNotFoundException;
import com.hunter.repository.AccountRepository;
import com.hunter.repository.IcpAccountRepository;
import com.hunter.repository.IcpRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProspectService {

    private final AccountRepository accountRepository;
    private final IcpRepository icpRepository;
    private final IcpAccountRepository icpAccountRepository;

    public ProspectService(
            AccountRepository accountRepository,
            IcpRepository icpRepository,
            IcpAccountRepository icpAccountRepository) {
        this.accountRepository = accountRepository;
        this.icpRepository = icpRepository;
        this.icpAccountRepository = icpAccountRepository;
    }

    @Transactional
    public ProspectResponse createProspect(Integer workspaceId, Integer icpId, CreateProspectRequest request) {
        ensureIcpExists(workspaceId, icpId);

        String domain = request.getDomain().trim();
        if (accountRepository.existsByCompanyIdAndDomain(workspaceId, domain)) {
            throw new BadRequestException("Prospect with domain '" + domain + "' already exists in workspace " + workspaceId);
        }
        String apolloOrgId = request.getApolloOrgId();
        if (apolloOrgId != null && !apolloOrgId.isBlank()
                && accountRepository.existsByCompanyIdAndApolloOrgId(workspaceId, apolloOrgId.trim())) {
            throw new BadRequestException("Prospect with apolloOrgId '" + apolloOrgId + "' already exists in workspace " + workspaceId);
        }

        Account account = new Account();
        account.setCompanyId(workspaceId);
        account.setApolloOrgId(apolloOrgId != null && !apolloOrgId.isBlank() ? apolloOrgId.trim() : null);
        account.setDomain(domain);
        account.setName(request.getName().trim());
        account.setWebsite(request.getWebsite());
        account.setIndustry(request.getIndustry());
        account.setHqCountry(request.getHqCountry());
        account.setEmployeeCount(request.getEmployeeCount());

        Account savedAccount = accountRepository.save(account);

        IcpAccount link = new IcpAccount();
        link.setId(new IcpAccountId(workspaceId, icpId, savedAccount.getId()));
        icpAccountRepository.save(link);

        return ProspectResponse.from(savedAccount);
    }

    @Transactional(readOnly = true)
    public List<ProspectResponse> getProspectsByIcp(Integer workspaceId, Integer icpId) {
        ensureIcpExists(workspaceId, icpId);
        return icpAccountRepository.findProspectsByCompanyIdAndIcpId(workspaceId, icpId)
                .stream()
                .map(ProspectResponse::from)
                .toList();
    }

    @Transactional
    public ProspectResponse updateProspect(
            Integer workspaceId, Integer icpId, Integer prospectId, UpdateProspectRequest request) {
        ensureProspectLinkedToIcp(workspaceId, icpId, prospectId);

        Account account = accountRepository.findByIdAndCompanyId(prospectId, workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Prospect " + prospectId + " not found in workspace " + workspaceId));

        if (request.getName() != null) {
            if (request.getName().isBlank()) {
                throw new BadRequestException("Prospect name cannot be blank");
            }
            account.setName(request.getName().trim());
        }
        if (request.getDomain() != null) {
            if (request.getDomain().isBlank()) {
                throw new BadRequestException("Domain cannot be blank");
            }
            String newDomain = request.getDomain().trim();
            if (!newDomain.equals(account.getDomain())
                    && accountRepository.existsByCompanyIdAndDomain(workspaceId, newDomain)) {
                throw new BadRequestException("Prospect with domain '" + newDomain + "' already exists in workspace " + workspaceId);
            }
            account.setDomain(newDomain);
        }
        if (request.getApolloOrgId() != null) {
            String newApolloId = request.getApolloOrgId().isBlank() ? null : request.getApolloOrgId().trim();
            if (newApolloId != null && !newApolloId.equals(account.getApolloOrgId())
                    && accountRepository.existsByCompanyIdAndApolloOrgId(workspaceId, newApolloId)) {
                throw new BadRequestException("Prospect with apolloOrgId '" + newApolloId + "' already exists in workspace " + workspaceId);
            }
            account.setApolloOrgId(newApolloId);
        }
        if (request.getWebsite() != null) {
            account.setWebsite(request.getWebsite());
        }
        if (request.getIndustry() != null) {
            account.setIndustry(request.getIndustry());
        }
        if (request.getHqCountry() != null) {
            account.setHqCountry(request.getHqCountry());
        }
        if (request.getEmployeeCount() != null) {
            account.setEmployeeCount(request.getEmployeeCount());
        }

        return ProspectResponse.from(accountRepository.save(account));
    }

    @Transactional
    public void deleteProspect(Integer workspaceId, Integer icpId, Integer prospectId) {
        IcpAccountId linkId = ensureProspectLinkedToIcp(workspaceId, icpId, prospectId);
        icpAccountRepository.deleteById(linkId);
        accountRepository.findByIdAndCompanyId(prospectId, workspaceId)
                .ifPresent(accountRepository::delete);
    }

    private void ensureIcpExists(Integer workspaceId, Integer icpId) {
        if (!icpRepository.existsByIdAndCompanyId(icpId, workspaceId)) {
            throw new ResourceNotFoundException(
                    "ICP " + icpId + " not found in workspace " + workspaceId);
        }
    }

    private IcpAccountId ensureProspectLinkedToIcp(Integer workspaceId, Integer icpId, Integer prospectId) {
        ensureIcpExists(workspaceId, icpId);
        IcpAccountId linkId = new IcpAccountId(workspaceId, icpId, prospectId);
        if (!icpAccountRepository.existsById(linkId)) {
            throw new ResourceNotFoundException(
                    "Prospect " + prospectId + " not found in ICP " + icpId);
        }
        return linkId;
    }
}
