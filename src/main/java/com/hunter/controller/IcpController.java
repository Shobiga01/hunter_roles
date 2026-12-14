package com.hunter.controller;

import com.hunter.dto.CreateIcpRequest;
import com.hunter.dto.IcpResponse;
import com.hunter.dto.UpdateIcpRequest;
import com.hunter.service.IcpService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/workspaces/{workspaceId}/icps")
public class IcpController {

    private final IcpService icpService;

    public IcpController(IcpService icpService) {
        this.icpService = icpService;
    }

    // TODO: Add @PreAuthorize (ADMIN only) after Dev 1 pushes security
    @PostMapping
    public ResponseEntity<IcpResponse> createIcp(
            @PathVariable Integer workspaceId,
            @Valid @RequestBody CreateIcpRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(icpService.createIcp(workspaceId, request));
    }

    // TODO: Add @PreAuthorize (ADMIN or assigned workspace USER) after Dev 1 pushes security
    @GetMapping
    public ResponseEntity<List<IcpResponse>> getAllIcps(@PathVariable Integer workspaceId) {
        return ResponseEntity.ok(icpService.getAllIcps(workspaceId));
    }

    // TODO: Add @PreAuthorize (ADMIN or assigned workspace USER) after Dev 1 pushes security
    @GetMapping("/{icpId}")
    public ResponseEntity<IcpResponse> getIcpById(
            @PathVariable Integer workspaceId,
            @PathVariable Integer icpId) {
        return ResponseEntity.ok(icpService.getIcpById(workspaceId, icpId));
    }

    // TODO: Add @PreAuthorize (ADMIN or assigned workspace USER) after Dev 1 pushes security
    @PatchMapping("/{icpId}")
    public ResponseEntity<IcpResponse> updateIcp(
            @PathVariable Integer workspaceId,
            @PathVariable Integer icpId,
            @Valid @RequestBody UpdateIcpRequest request) {
        return ResponseEntity.ok(icpService.updateIcp(workspaceId, icpId, request));
    }

    // TODO: Add @PreAuthorize (ADMIN only) after Dev 1 pushes security
    @DeleteMapping("/{icpId}")
    public ResponseEntity<Void> deleteIcp(
            @PathVariable Integer workspaceId,
            @PathVariable Integer icpId) {
        icpService.deleteIcp(workspaceId, icpId);
        return ResponseEntity.noContent().build();
    }
}
