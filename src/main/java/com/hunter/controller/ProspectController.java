package com.hunter.controller;

import com.hunter.dto.CreateProspectRequest;
import com.hunter.dto.ProspectResponse;
import com.hunter.dto.UpdateProspectRequest;
import com.hunter.service.ProspectService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/workspaces/{workspaceId}/icps/{icpId}/prospects")
public class ProspectController {

    private final ProspectService prospectService;

    public ProspectController(ProspectService prospectService) {
        this.prospectService = prospectService;
    }

    @PreAuthorize("@workspaceAccess.hasPermission(authentication, #workspaceId, 'PROSPECT', 'CREATE')")
    @PostMapping
    public ResponseEntity<ProspectResponse> createProspect(
            @PathVariable Integer workspaceId,
            @PathVariable Integer icpId,
            @Valid @RequestBody CreateProspectRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(prospectService.createProspect(workspaceId, icpId, request));
    }

    @PreAuthorize("@workspaceAccess.hasPermission(authentication, #workspaceId, 'PROSPECT', 'READ')")
    @GetMapping
    public ResponseEntity<List<ProspectResponse>> getProspectsByIcp(
            @PathVariable Integer workspaceId,
            @PathVariable Integer icpId) {
        return ResponseEntity.ok(prospectService.getProspectsByIcp(workspaceId, icpId));
    }

    @PreAuthorize("@workspaceAccess.hasPermission(authentication, #workspaceId, 'PROSPECT', 'UPDATE')")
    @PatchMapping("/{prospectId}")
    public ResponseEntity<ProspectResponse> updateProspect(
            @PathVariable Integer workspaceId,
            @PathVariable Integer icpId,
            @PathVariable Integer prospectId,
            @Valid @RequestBody UpdateProspectRequest request) {
        return ResponseEntity.ok(
                prospectService.updateProspect(workspaceId, icpId, prospectId, request));
    }

    @PreAuthorize("@workspaceAccess.hasPermission(authentication, #workspaceId, 'PROSPECT', 'DELETE')")
    @DeleteMapping("/{prospectId}")
    public ResponseEntity<Void> deleteProspect(
            @PathVariable Integer workspaceId,
            @PathVariable Integer icpId,
            @PathVariable Integer prospectId) {
        prospectService.deleteProspect(workspaceId, icpId, prospectId);
        return ResponseEntity.noContent().build();
    }
}
