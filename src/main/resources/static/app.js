const HunterApp = (() => {
    const TOKEN_KEY = "hunter_token";
    const WS_KEY = "hunter_workspace_id";
    const ICP_KEY = "hunter_icp_id";

    let currentUser = null;

    function getToken() {
        return sessionStorage.getItem(TOKEN_KEY);
    }

    function setToken(token) {
        sessionStorage.setItem(TOKEN_KEY, token);
    }

    function clearSession() {
        sessionStorage.removeItem(TOKEN_KEY);
        sessionStorage.removeItem(WS_KEY);
        sessionStorage.removeItem(ICP_KEY);
    }

    function showToast(message, isError = false) {
        let el = document.getElementById("toast");
        if (!el) {
            el = document.createElement("div");
            el.id = "toast";
            document.body.appendChild(el);
        }
        el.textContent = message;
        el.className = "toast" + (isError ? " error" : "");
        clearTimeout(el._timer);
        el._timer = setTimeout(() => {
            el.className = "toast hidden";
        }, 3200);
    }

    function showAlert(id, message, isOk = false) {
        const box = document.getElementById(id);
        if (!box) return;
        if (!message) {
            box.className = "alert hidden";
            box.textContent = "";
            return;
        }
        box.className = "alert " + (isOk ? "alert-ok" : "alert-error");
        box.textContent = message;
    }

    async function api(path, options = {}) {
        const headers = { ...(options.headers || {}) };
        if (options.body && !headers["Content-Type"]) {
            headers["Content-Type"] = "application/json";
        }
        const token = getToken();
        if (token) {
            headers["Authorization"] = "Bearer " + token;
        }

        const res = await fetch(path, { ...options, headers });
        if (res.status === 204) return null;

        const text = await res.text();
        let data = null;
        try {
            data = text ? JSON.parse(text) : null;
        } catch {
            data = null;
        }

        if (!res.ok) {
            if (res.status === 401 && !path.startsWith("/auth/login") && !path.startsWith("/auth/register")) {
                clearSession();
                window.location.href = "/index.html";
                throw new Error("Session expired");
            }
            const msg = (data && (data.detail || data.message || data.title)) || `Request failed (${res.status})`;
            throw new Error(msg);
        }
        return data;
    }

    function hasPerm(resource, action) {
        if (!currentUser) return false;
        if (currentUser.admin) return true;
        const key = `${resource}:${action}`.toUpperCase();
        return Array.isArray(currentUser.permissions) && currentUser.permissions.includes(key);
    }

    function escapeHtml(str) {
        if (str === null || str === undefined) return "";
        return String(str)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;");
    }

    async function requireAuth(activeNav) {
        if (!getToken()) {
            window.location.href = "/index.html";
            return null;
        }
        try {
            currentUser = await api("/auth/me");
        } catch {
            clearSession();
            window.location.href = "/index.html";
            return null;
        }
        renderTopbar(activeNav);
        return currentUser;
    }

    function renderTopbar(activeNav) {
        const host = document.getElementById("topbar");
        if (!host || !currentUser) return;

        const navItems = [];
        if (currentUser.admin) {
            navItems.push({ id: "workspaces", label: "Workspaces", href: "/workspaces.html" });
        }
        navItems.push({ id: "icps", label: "ICPs", href: "/icps.html" });
        navItems.push({ id: "prospects", label: "Prospects", href: "/prospects.html" });
        if (currentUser.admin) {
            navItems.push({ id: "permissions", label: "Permissions", href: "/permissions.html" });
        }

        const linksHtml = navItems
            .map(
                (item) =>
                    `<a class="nav-link ${item.id === activeNav ? "active" : ""}" href="${item.href}">${item.label}</a>`
            )
            .join("");

        host.innerHTML = `
            <div class="topbar-left">
                <div class="brand-mark"><span class="brand-dot"></span>Hunter Desk</div>
                <nav class="nav-links">${linksHtml}</nav>
            </div>
            <div class="topbar-right">
                <div class="user-chip">
                    <span>${escapeHtml(currentUser.name)}</span>
                    <span class="role-pill ${currentUser.admin ? "admin" : "user"}">${escapeHtml(currentUser.role)}</span>
                </div>
                <button class="btn btn-sm" id="logoutBtn">Sign out</button>
            </div>
        `;
        document.getElementById("logoutBtn").addEventListener("click", () => {
            clearSession();
            window.location.href = "/index.html";
        });
    }

    function getActiveWorkspaceId() {
        const stored = sessionStorage.getItem(WS_KEY);
        if (currentUser && !currentUser.admin) {
            return currentUser.companyId;
        }
        return stored ? Number(stored) : null;
    }

    /* ---------- 1. Login Page ---------- */
    function initLogin() {
        if (getToken()) {
            api("/auth/me")
                .then((me) => {
                    window.location.href = me.admin ? "/workspaces.html" : "/icps.html";
                })
                .catch(() => clearSession());
        }
        const form = document.getElementById("loginForm");
        form.addEventListener("submit", async (e) => {
            e.preventDefault();
            showAlert("loginAlert", "");
            const email = document.getElementById("email").value.trim();
            const password = document.getElementById("password").value;
            try {
                const res = await api("/auth/login", {
                    method: "POST",
                    body: JSON.stringify({ email, password })
                });
                setToken(res.accessToken);
                const me = await api("/auth/me");
                if (!me.admin && me.companyId) {
                    sessionStorage.setItem(WS_KEY, String(me.companyId));
                }
                window.location.href = me.admin ? "/workspaces.html" : "/icps.html";
            } catch (err) {
                showAlert("loginAlert", err.message);
            }
        });
    }

    /* ---------- 2. Register Page ---------- */
    function initRegister() {
        const form = document.getElementById("registerForm");
        form.addEventListener("submit", async (e) => {
            e.preventDefault();
            showAlert("registerAlert", "");
            const payload = {
                name: document.getElementById("name").value.trim(),
                email: document.getElementById("email").value.trim(),
                password: document.getElementById("password").value,
                companyName: document.getElementById("companyName").value.trim(),
                companyDomain: document.getElementById("companyDomain").value.trim()
            };
            try {
                await api("/auth/register", {
                    method: "POST",
                    body: JSON.stringify(payload)
                });
                showAlert("registerAlert", "Workspace registered! Redirecting to sign in...", true);
                setTimeout(() => {
                    window.location.href = "/index.html";
                }, 1100);
            } catch (err) {
                showAlert("registerAlert", err.message);
            }
        });
    }

    /* ---------- 3. Admin Workspaces Page ---------- */
    async function initWorkspaces() {
        const me = await requireAuth("workspaces");
        if (!me) return;
        if (!me.admin) {
            window.location.href = "/icps.html";
            return;
        }

        const grid = document.getElementById("wsGrid");
        try {
            const list = await api("/workspaces");
            if (!list.length) {
                grid.innerHTML = `<div class="empty-state">No workspaces found.</div>`;
                return;
            }
            grid.innerHTML = list
                .map(
                    (ws) => `
                <div class="ws-card">
                    <div>
                        <div class="ws-card-top">
                            <h3>${escapeHtml(ws.name)}</h3>
                            <span class="mono">#${ws.id}</span>
                        </div>
                        <div class="ws-domain">${escapeHtml(ws.domain)}</div>
                    </div>
                    <div class="actions-cell">
                        <button class="btn btn-dark btn-sm" onclick="HunterApp.openWorkspace(${ws.id}, 'icps')">Open ICPs</button>
                        <button class="btn btn-sm" onclick="HunterApp.openWorkspace(${ws.id}, 'prospects')">Prospects</button>
                    </div>
                </div>`
                )
                .join("");
        } catch (err) {
            showAlert("wsAlert", err.message);
        }
    }

    function openWorkspace(wsId, target) {
        sessionStorage.setItem(WS_KEY, String(wsId));
        sessionStorage.removeItem(ICP_KEY);
        window.location.href = target === "prospects" ? "/prospects.html" : "/icps.html";
    }

    /* ---------- 4. ICP Page ---------- */
    async function initIcps() {
        const me = await requireAuth("icps");
        if (!me) return;

        let workspaceId = getActiveWorkspaceId();
        if (!workspaceId && me.admin) {
            const list = await api("/workspaces");
            if (list.length) {
                workspaceId = list[0].id;
                sessionStorage.setItem(WS_KEY, String(workspaceId));
            }
        }
        if (!workspaceId) {
            showAlert("icpAlert", "No workspace assigned.");
            return;
        }

        const wsInfo = await api(`/workspaces/${workspaceId}`);
        document.getElementById("wsBadge").textContent = `${wsInfo.name} (#${wsInfo.id})`;

        const newBtn = document.getElementById("newIcpBtn");
        if (hasPerm("ICP", "CREATE")) {
            newBtn.classList.remove("hidden");
            newBtn.onclick = () => openIcpDrawer(workspaceId, null);
        }

        let icps = [];
        let selectedIcp = null;

        async function loadIcps(selectId = null) {
            try {
                icps = await api(`/workspaces/${workspaceId}/icps`);
                renderIcpList();
                if (icps.length) {
                    const target = icps.find((x) => x.id === selectId) || icps[0];
                    selectIcp(target);
                } else {
                    selectedIcp = null;
                    document.getElementById("icpDetail").innerHTML =
                        `<div class="empty-state">No ICPs in this workspace yet.</div>`;
                }
            } catch (err) {
                showAlert("icpAlert", err.message);
            }
        }

        function renderIcpList() {
            const ul = document.getElementById("icpList");
            if (!icps.length) {
                ul.innerHTML = `<li class="empty-state">Empty</li>`;
                return;
            }
            ul.innerHTML = icps
                .map(
                    (icp) => `
                <li class="icp-item ${selectedIcp && selectedIcp.id === icp.id ? "active" : ""}" data-id="${icp.id}">
                    <div class="icp-item-title">${escapeHtml(icp.name)}</div>
                    <div class="icp-item-meta">${(icp.industries || []).slice(0, 2).join(", ") || "All industries"} · ${icp.minSize ?? 0}–${icp.maxSize ?? "∞"} emp</div>
                </li>`
                )
                .join("");

            ul.querySelectorAll(".icp-item").forEach((li) => {
                li.addEventListener("click", () => {
                    const found = icps.find((x) => x.id === Number(li.dataset.id));
                    if (found) selectIcp(found);
                });
            });
        }

        function selectIcp(icp) {
            selectedIcp = icp;
            sessionStorage.setItem(ICP_KEY, String(icp.id));
            renderIcpList();

            const industries = (icp.industries || []).map((t) => `<span class="tag">${escapeHtml(t)}</span>`).join("") || `<span class="tag">Any</span>`;
            const countries = (icp.hqCountries || []).map((t) => `<span class="tag">${escapeHtml(t)}</span>`).join("") || `<span class="tag">Any</span>`;
            const sizeRange = `${icp.minSize ?? 0} – ${icp.maxSize ?? "∞"} employees`;

            const editBtn = hasPerm("ICP", "UPDATE")
                ? `<button class="btn btn-sm" id="editIcpBtn">Edit ICP</button>`
                : "";
            const delBtn = hasPerm("ICP", "DELETE")
                ? `<button class="btn btn-danger btn-sm" id="deleteIcpBtn">Delete</button>`
                : "";
            const prospectsBtn = hasPerm("PROSPECT", "READ")
                ? `<button class="btn btn-dark btn-sm" id="viewProspectsBtn">View Prospects →</button>`
                : "";

            document.getElementById("icpDetail").innerHTML = `
                <div class="detail-body">
                    <div class="detail-title-row">
                        <div>
                            <div class="eyebrow">ICP #${icp.id}</div>
                            <h2>${escapeHtml(icp.name)}</h2>
                        </div>
                        <div class="actions-cell">
                            ${prospectsBtn}
                            ${editBtn}
                            ${delBtn}
                        </div>
                    </div>
                    <p class="detail-desc">${escapeHtml(icp.description || "No description provided.")}</p>
                    <div class="kv-grid">
                        <div>
                            <div class="kv-label">Industries</div>
                            <div class="tag-list">${industries}</div>
                        </div>
                        <div>
                            <div class="kv-label">HQ Countries</div>
                            <div class="tag-list">${countries}</div>
                        </div>
                        <div>
                            <div class="kv-label">Company Size</div>
                            <div class="mono">${escapeHtml(sizeRange)}</div>
                        </div>
                    </div>
                </div>
            `;

            if (hasPerm("PROSPECT", "READ")) {
                document.getElementById("viewProspectsBtn").onclick = () => {
                    sessionStorage.setItem(ICP_KEY, String(icp.id));
                    window.location.href = "/prospects.html";
                };
            }
            if (hasPerm("ICP", "UPDATE")) {
                document.getElementById("editIcpBtn").onclick = () => openIcpDrawer(workspaceId, icp);
            }
            if (hasPerm("ICP", "DELETE")) {
                document.getElementById("deleteIcpBtn").onclick = async () => {
                    if (!confirm(`Delete ICP "${icp.name}"?`)) return;
                    try {
                        await api(`/workspaces/${workspaceId}/icps/${icp.id}`, { method: "DELETE" });
                        showToast("ICP deleted");
                        await loadIcps();
                    } catch (err) {
                        showToast(err.message, true);
                    }
                };
            }
        }

        function openIcpDrawer(wsId, icp) {
            const backdrop = document.getElementById("drawerBackdrop");
            document.getElementById("drawerTitle").textContent = icp ? "Edit ICP" : "New ICP";
            document.getElementById("icpName").value = icp ? icp.name : "";
            document.getElementById("icpDesc").value = icp ? icp.description || "" : "";
            document.getElementById("icpIndustries").value = icp && icp.industries ? icp.industries.join(", ") : "";
            document.getElementById("icpCountries").value = icp && icp.hqCountries ? icp.hqCountries.join(", ") : "";
            document.getElementById("icpMin").value = icp && icp.minSize != null ? icp.minSize : "";
            document.getElementById("icpMax").value = icp && icp.maxSize != null ? icp.maxSize : "";
            showAlert("drawerAlert", "");
            backdrop.classList.remove("hidden");

            document.getElementById("icpForm").onsubmit = async (e) => {
                e.preventDefault();
                const splitCsv = (val) =>
                    val
                        .split(",")
                        .map((s) => s.trim())
                        .filter(Boolean);
                const payload = {
                    name: document.getElementById("icpName").value.trim(),
                    description: document.getElementById("icpDesc").value.trim(),
                    industries: splitCsv(document.getElementById("icpIndustries").value),
                    hqCountries: splitCsv(document.getElementById("icpCountries").value),
                    minSize: document.getElementById("icpMin").value ? Number(document.getElementById("icpMin").value) : null,
                    maxSize: document.getElementById("icpMax").value ? Number(document.getElementById("icpMax").value) : null
                };
                try {
                    const saved = icp
                        ? await api(`/workspaces/${wsId}/icps/${icp.id}`, {
                              method: "PATCH",
                              body: JSON.stringify(payload)
                          })
                        : await api(`/workspaces/${wsId}/icps`, {
                              method: "POST",
                              body: JSON.stringify(payload)
                          });
                    backdrop.classList.add("hidden");
                    showToast(icp ? "ICP updated" : "ICP created");
                    await loadIcps(saved.id);
                } catch (err) {
                    showAlert("drawerAlert", err.message);
                }
            };
        }

        document.getElementById("closeDrawerBtn").onclick = () =>
            document.getElementById("drawerBackdrop").classList.add("hidden");

        await loadIcps();
    }

    /* ---------- 5. Prospect Page ---------- */
    async function initProspects() {
        const me = await requireAuth("prospects");
        if (!me) return;

        let workspaceId = getActiveWorkspaceId();
        if (!workspaceId && me.admin) {
            const list = await api("/workspaces");
            if (list.length) {
                workspaceId = list[0].id;
                sessionStorage.setItem(WS_KEY, String(workspaceId));
            }
        }
        if (!workspaceId) {
            showAlert("prospectAlert", "No workspace assigned.");
            return;
        }

        const icps = await api(`/workspaces/${workspaceId}/icps`);
        const select = document.getElementById("icpSelector");
        if (!icps.length) {
            document.getElementById("prospectTableBody").innerHTML =
                `<tr><td colspan="7" class="empty-state">Create an ICP first to view prospects.</td></tr>`;
            return;
        }

        let currentIcpId = Number(sessionStorage.getItem(ICP_KEY)) || icps[0].id;
        if (!icps.some((i) => i.id === currentIcpId)) {
            currentIcpId = icps[0].id;
        }

        select.innerHTML = icps
            .map((i) => `<option value="${i.id}" ${i.id === currentIcpId ? "selected" : ""}>${escapeHtml(i.name)} (#${i.id})</option>`)
            .join("");

        select.onchange = () => {
            currentIcpId = Number(select.value);
            sessionStorage.setItem(ICP_KEY, String(currentIcpId));
            loadProspects();
        };

        const addBtn = document.getElementById("newProspectBtn");
        if (hasPerm("PROSPECT", "CREATE")) {
            addBtn.classList.remove("hidden");
            addBtn.onclick = () => openProspectDrawer(null);
        }

        const canUpdate = hasPerm("PROSPECT", "UPDATE");
        const canDelete = hasPerm("PROSPECT", "DELETE");
        if (!canUpdate && !canDelete) {
            document.getElementById("prospectActionHeader").classList.add("hidden");
        }

        async function loadProspects() {
            const tbody = document.getElementById("prospectTableBody");
            try {
                const prospects = await api(`/workspaces/${workspaceId}/icps/${currentIcpId}/prospects`);
                if (!prospects.length) {
                    tbody.innerHTML = `<tr><td colspan="7" class="empty-state">No prospects linked to this ICP yet.</td></tr>`;
                    return;
                }
                tbody.innerHTML = prospects
                    .map((p) => {
                        const actions =
                            canUpdate || canDelete
                                ? `<td><div class="actions-cell">
                                    ${canUpdate ? `<button class="btn btn-sm" data-edit="${p.id}">Edit</button>` : ""}
                                    ${canDelete ? `<button class="btn btn-danger btn-sm" data-del="${p.id}">Delete</button>` : ""}
                                  </div></td>`
                                : "";
                        return `
                            <tr>
                                <td><strong>${escapeHtml(p.name)}</strong></td>
                                <td class="mono">${escapeHtml(p.domain)}</td>
                                <td>${escapeHtml(p.industry || "—")}</td>
                                <td>${escapeHtml(p.hqCountry || "—")}</td>
                                <td class="mono">${p.employeeCount ?? "—"}</td>
                                <td class="mono">${escapeHtml(p.apolloOrgId || "—")}</td>
                                ${actions}
                            </tr>`;
                    })
                    .join("");

                if (canUpdate) {
                    tbody.querySelectorAll("[data-edit]").forEach((btn) => {
                        btn.onclick = () => {
                            const found = prospects.find((x) => x.id === Number(btn.dataset.edit));
                            if (found) openProspectDrawer(found);
                        };
                    });
                }
                if (canDelete) {
                    tbody.querySelectorAll("[data-del]").forEach((btn) => {
                        btn.onclick = async () => {
                            if (!confirm("Delete this prospect?")) return;
                            try {
                                await api(`/workspaces/${workspaceId}/icps/${currentIcpId}/prospects/${btn.dataset.del}`, {
                                    method: "DELETE"
                                });
                                showToast("Prospect deleted");
                                await loadProspects();
                            } catch (err) {
                                showToast(err.message, true);
                            }
                        };
                    });
                }
            } catch (err) {
                showAlert("prospectAlert", err.message);
            }
        }

        function openProspectDrawer(prospect) {
            const backdrop = document.getElementById("drawerBackdrop");
            document.getElementById("drawerTitle").textContent = prospect ? "Edit Prospect" : "Add Prospect";
            document.getElementById("pName").value = prospect ? prospect.name : "";
            document.getElementById("pDomain").value = prospect ? prospect.domain : "";
            document.getElementById("pApollo").value = prospect ? prospect.apolloOrgId || "" : "";
            document.getElementById("pWebsite").value = prospect ? prospect.website || "" : "";
            document.getElementById("pIndustry").value = prospect ? prospect.industry || "" : "";
            document.getElementById("pCountry").value = prospect ? prospect.hqCountry || "" : "";
            document.getElementById("pEmployees").value = prospect && prospect.employeeCount != null ? prospect.employeeCount : "";
            showAlert("drawerAlert", "");
            backdrop.classList.remove("hidden");

            document.getElementById("prospectForm").onsubmit = async (e) => {
                e.preventDefault();
                const payload = {
                    name: document.getElementById("pName").value.trim(),
                    domain: document.getElementById("pDomain").value.trim(),
                    apolloOrgId: document.getElementById("pApollo").value.trim() || null,
                    website: document.getElementById("pWebsite").value.trim() || null,
                    industry: document.getElementById("pIndustry").value.trim() || null,
                    hqCountry: document.getElementById("pCountry").value.trim() || null,
                    employeeCount: document.getElementById("pEmployees").value
                        ? Number(document.getElementById("pEmployees").value)
                        : null
                };
                try {
                    if (prospect) {
                        await api(`/workspaces/${workspaceId}/icps/${currentIcpId}/prospects/${prospect.id}`, {
                            method: "PATCH",
                            body: JSON.stringify(payload)
                        });
                    } else {
                        await api(`/workspaces/${workspaceId}/icps/${currentIcpId}/prospects`, {
                            method: "POST",
                            body: JSON.stringify(payload)
                        });
                    }
                    backdrop.classList.add("hidden");
                    showToast(prospect ? "Prospect updated" : "Prospect created");
                    await loadProspects();
                } catch (err) {
                    showAlert("drawerAlert", err.message);
                }
            };
        }

        document.getElementById("closeDrawerBtn").onclick = () =>
            document.getElementById("drawerBackdrop").classList.add("hidden");

        await loadProspects();
    }

    /* ---------- 6. Admin Permissions Page ---------- */
    async function initPermissions() {
        const me = await requireAuth("permissions");
        if (!me) return;
        if (!me.admin) {
            window.location.href = "/icps.html";
            return;
        }

        let resources = [];
        let actions = [];
        let roles = [];
        let users = [];
        let selectedRoleId = null;

        async function refreshAll() {
            try {
                [resources, actions, roles, users] = await Promise.all([
                    api("/rbac/resources"),
                    api("/rbac/actions"),
                    api("/rbac/roles"),
                    api("/rbac/users")
                ]);
                renderResourcesAndActions();
                renderRoleSelect();
                renderMatrix();
                renderUsers();
            } catch (err) {
                showAlert("rbacAlert", err.message);
            }
        }

        function renderResourcesAndActions() {
            document.getElementById("resourceChips").innerHTML = resources
                .map(
                    (r) => `<span class="chip">${escapeHtml(r.name)} <button title="Delete" data-del-res="${r.id}">×</button></span>`
                )
                .join("");

            document.getElementById("actionChips").innerHTML = actions
                .map(
                    (a) => `<span class="chip">${escapeHtml(a.name)} <button title="Delete" data-del-act="${a.id}">×</button></span>`
                )
                .join("");

            document.querySelectorAll("[data-del-res]").forEach((b) => {
                b.onclick = async () => {
                    try {
                        await api(`/rbac/resources/${b.dataset.delRes}`, { method: "DELETE" });
                        showToast("Resource deleted");
                        await refreshAll();
                    } catch (err) {
                        showToast(err.message, true);
                    }
                };
            });
            document.querySelectorAll("[data-del-act]").forEach((b) => {
                b.onclick = async () => {
                    try {
                        await api(`/rbac/actions/${b.dataset.delAct}`, { method: "DELETE" });
                        showToast("Action deleted");
                        await refreshAll();
                    } catch (err) {
                        showToast(err.message, true);
                    }
                };
            });
        }

        function renderRoleSelect() {
            const editableRoles = roles.filter((r) => !r.globalAdmin);
            if (!selectedRoleId || !editableRoles.some((r) => r.id === selectedRoleId)) {
                selectedRoleId = editableRoles.length ? editableRoles[0].id : null;
            }
            const select = document.getElementById("roleSelect");
            select.innerHTML = editableRoles
                .map(
                    (r) =>
                        `<option value="${r.id}" ${r.id === selectedRoleId ? "selected" : ""}>${escapeHtml(r.name)}${r.companyId ? ` (WS #${r.companyId})` : " (Global Default)"}</option>`
                )
                .join("");
            select.onchange = () => {
                selectedRoleId = Number(select.value);
                renderMatrix();
            };
        }

        function renderMatrix() {
            const role = roles.find((r) => r.id === selectedRoleId);
            const thead = document.getElementById("matrixHead");
            const tbody = document.getElementById("matrixBody");
            if (!role) {
                tbody.innerHTML = `<tr><td class="empty-state">No editable roles found.</td></tr>`;
                return;
            }
            const permSet = new Set(role.permissions || []);

            thead.innerHTML =
                `<tr><th>Resource</th>` +
                actions.map((a) => `<th>${escapeHtml(a.name)}</th>`).join("") +
                `</tr>`;

            tbody.innerHTML = resources
                .map(
                    (r) =>
                        `<tr><td><strong>${escapeHtml(r.name)}</strong></td>` +
                        actions
                            .map((a) => {
                                const key = `${r.name.toUpperCase()}:${a.name.toUpperCase()}`;
                                const checked = permSet.has(key) ? "checked" : "";
                                return `<td><input type="checkbox" class="matrix-check" data-res="${r.id}" data-act="${a.id}" ${checked}></td>`;
                            })
                            .join("") +
                        `</tr>`
                )
                .join("");
        }

        function renderUsers() {
            const editableRoles = roles.filter((r) => !r.globalAdmin);
            const tbody = document.getElementById("usersTableBody");
            tbody.innerHTML = users
                .map((u) => {
                    const roleControl =
                        u.role === "ADMIN"
                            ? `<span class="role-pill admin">GLOBAL ADMIN</span>`
                            : `<select class="user-role-select" data-user="${u.id}">
                                ${editableRoles
                                    .filter((r) => !r.companyId || r.companyId === u.companyId)
                                    .map(
                                        (r) =>
                                            `<option value="${r.id}" ${r.id === u.roleId ? "selected" : ""}>${escapeHtml(r.name)}</option>`
                                    )
                                    .join("")}
                               </select>`;
                    return `
                        <tr>
                            <td class="mono">#${u.id}</td>
                            <td>${escapeHtml(u.name)}</td>
                            <td class="mono">${escapeHtml(u.email)}</td>
                            <td class="mono">${u.companyId ? `#${u.companyId}` : "ALL"}</td>
                            <td>${roleControl}</td>
                        </tr>`;
                })
                .join("");

            tbody.querySelectorAll(".user-role-select").forEach((sel) => {
                sel.onchange = async () => {
                    try {
                        await api(`/rbac/users/${sel.dataset.user}/role`, {
                            method: "PATCH",
                            body: JSON.stringify({ roleId: Number(sel.value) })
                        });
                        showToast("User role updated");
                    } catch (err) {
                        showToast(err.message, true);
                        await refreshAll();
                    }
                };
            });
        }

        document.getElementById("addResourceForm").onsubmit = async (e) => {
            e.preventDefault();
            const input = document.getElementById("newResourceName");
            try {
                await api("/rbac/resources", { method: "POST", body: JSON.stringify({ name: input.value }) });
                input.value = "";
                showToast("Resource added");
                await refreshAll();
            } catch (err) {
                showToast(err.message, true);
            }
        };

        document.getElementById("addActionForm").onsubmit = async (e) => {
            e.preventDefault();
            const input = document.getElementById("newActionName");
            try {
                await api("/rbac/actions", { method: "POST", body: JSON.stringify({ name: input.value }) });
                input.value = "";
                showToast("Action added");
                await refreshAll();
            } catch (err) {
                showToast(err.message, true);
            }
        };

        document.getElementById("addRoleForm").onsubmit = async (e) => {
            e.preventDefault();
            const nameInput = document.getElementById("newRoleName");
            const wsInput = document.getElementById("newRoleCompanyId");
            try {
                const created = await api("/rbac/roles", {
                    method: "POST",
                    body: JSON.stringify({
                        name: nameInput.value,
                        companyId: wsInput.value ? Number(wsInput.value) : null
                    })
                });
                nameInput.value = "";
                wsInput.value = "";
                selectedRoleId = created.id;
                showToast("Role created");
                await refreshAll();
            } catch (err) {
                showToast(err.message, true);
            }
        };

        document.getElementById("saveMatrixBtn").onclick = async () => {
            if (!selectedRoleId) return;
            const checked = Array.from(document.querySelectorAll(".matrix-check:checked")).map((cb) => ({
                resourceId: Number(cb.dataset.res),
                actionId: Number(cb.dataset.act)
            }));
            try {
                await api(`/rbac/roles/${selectedRoleId}/permissions`, {
                    method: "PUT",
                    body: JSON.stringify({ permissions: checked })
                });
                showToast("Permissions saved");
                await refreshAll();
            } catch (err) {
                showToast(err.message, true);
            }
        };

        await refreshAll();
    }

    return {
        initLogin,
        initRegister,
        initWorkspaces,
        initIcps,
        initProspects,
        initPermissions,
        openWorkspace
    };
})();
