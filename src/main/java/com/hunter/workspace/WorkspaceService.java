package com.hunter.workspace;

import java.util.List;

import com.hunter.common.exception.ApiException;
import com.hunter.workspace.dto.WorkspaceResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

@Service
public class WorkspaceService {
    private final CompanyRepository companies;

    public WorkspaceService(CompanyRepository companies) {
        this.companies = companies;
    }

    @PreAuthorize("@workspaceAccess.isAdmin(authentication)")
    public List<WorkspaceResponse> getAllWorkspaces() {
        return companies.findAll().stream()
                .map(company -> new WorkspaceResponse(company.getId(), company.getName(),
                        company.getDomain(), company.getWebsite()))
                .toList();
    }

    @PreAuthorize("@workspaceAccess.canAccess(authentication, #companyId)")
    public WorkspaceResponse getWorkspace(int companyId) {
        return companies.findById(companyId)
                .map(company -> new WorkspaceResponse(company.getId(), company.getName(),
                        company.getDomain(), company.getWebsite()))
                .orElseThrow(() -> ApiException.notFound("Workspace not found: " + companyId));
    }
}
