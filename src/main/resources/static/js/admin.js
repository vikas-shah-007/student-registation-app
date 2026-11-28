const API_BASE = "/api";
let editingId = null;

// ---- Load dashboard stats -> GET /api/admin/stats ----
async function loadStats() {
    try {
        const res = await fetch(`${API_BASE}/admin/stats`);
        const data = await res.json();
        document.getElementById("statTotal").textContent = data.totalStudents;
        document.getElementById("statPaid").textContent = data.paidCount;
        document.getElementById("statUnpaid").textContent = data.unpaidCount;
    } catch (err) {
        console.error("Failed to load stats", err);
    }
}

// ---- Load students table, filtered by 'all' | 'paid' | 'unpaid' ----
async function loadStudents(filter = "all") {
    const tbody = document.getElementById("studentsBody");
    tbody.innerHTML = `<tr><td colspan="8">Loading...</td></tr>`;

    let url = `${API_BASE}/admin/students`;
    if (filter === "paid") url = `${API_BASE}/admin/students/paid`;
    if (filter === "unpaid") url = `${API_BASE}/admin/students/unpaid`;

    try {
        const res = await fetch(url);
        const students = await res.json();

        if (students.length === 0) {
            tbody.innerHTML = `<tr><td colspan="8">No students found.</td></tr>`;
            return;
        }

        tbody.innerHTML = "";
        students.forEach(s => {
            const tr = document.createElement("tr");
            const badgeClass = s.feeStatus === "PAID" ? "paid" : "unpaid";
            const toggleLabel = s.feeStatus === "PAID" ? "Mark Unpaid" : "Mark Paid";
            const toggleTarget = s.feeStatus === "PAID" ? "UNPAID" : "PAID";

            tr.innerHTML = `
                <td>${s.id}</td>
                <td>${s.name}</td>
                <td>${s.email}</td>
                <td>${s.phone}</td>
                <td>${s.courseName} (${s.courseCode})</td>
                <td><span class="badge ${badgeClass}">${s.feeStatus}</span></td>
                <td>${new Date(s.registeredAt).toLocaleDateString()}</td>
                <td class="row-actions">
                    <button class="secondary" onclick="openEdit(${s.id}, '${escapeStr(s.name)}', '${escapeStr(s.email)}', '${escapeStr(s.phone)}', '${s.courseCode}')">Edit</button>
                    <button onclick="toggleFee(${s.id}, '${toggleTarget}')">${toggleLabel}</button>
                    <button class="danger" onclick="deleteStudent(${s.id})">Delete</button>
                </td>
            `;
            tbody.appendChild(tr);
        });
    } catch (err) {
        tbody.innerHTML = `<tr><td colspan="8">Error loading students.</td></tr>`;
        console.error(err);
    }
}

function escapeStr(s) {
    return (s || "").replace(/'/g, "\\'");
}

// ---- Toggle fee status -> PATCH /api/admin/students/{id}/fee-status ----
async function toggleFee(id, newStatus) {
    try {
        const res = await fetch(`${API_BASE}/admin/students/${id}/fee-status`, {
            method: "PATCH",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ status: newStatus })
        });
        if (!res.ok) {
            const data = await res.json();
            throw new Error(data.message || "Failed to update fee status");
        }
        refreshAll();
    } catch (err) {
        alert(err.message);
    }
}

// ---- Delete student -> DELETE /api/admin/students/{id} ----
async function deleteStudent(id) {
    if (!confirm(`Delete student #${id}? This cannot be undone.`)) return;
    try {
        const res = await fetch(`${API_BASE}/admin/students/${id}`, { method: "DELETE" });
        if (!res.ok && res.status !== 204) {
            const data = await res.json();
            throw new Error(data.message || "Failed to delete student");
        }
        refreshAll();
    } catch (err) {
        alert(err.message);
    }
}

// ---- Edit panel ----
function openEdit(id, name, email, phone, courseCode) {
    editingId = id;
    document.getElementById("editId").textContent = id;
    document.getElementById("editName").value = name;
    document.getElementById("editEmail").value = email;
    document.getElementById("editPhone").value = phone;
    document.getElementById("editCourseCode").value = courseCode;
    document.getElementById("editCard").style.display = "block";
    document.getElementById("editCard").scrollIntoView({ behavior: "smooth" });
}

function closeEdit() {
    editingId = null;
    document.getElementById("editCard").style.display = "none";
}

// ---- Save edit -> PUT /api/admin/students/{id} ----
document.getElementById("editForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    const msgBox = document.getElementById("editMsg");
    msgBox.className = "msg";

    const payload = {
        name: document.getElementById("editName").value,
        email: document.getElementById("editEmail").value,
        phone: document.getElementById("editPhone").value,
        courseCode: document.getElementById("editCourseCode").value
    };

    try {
        const res = await fetch(`${API_BASE}/admin/students/${editingId}`, {
            method: "PUT",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload)
        });
        const data = await res.json();
        if (!res.ok) {
            throw new Error(data.message || Object.values(data).join(", "));
        }
        msgBox.classList.add("success");
        msgBox.textContent = "Student updated successfully.";
        refreshAll();
        setTimeout(closeEdit, 800);
    } catch (err) {
        msgBox.classList.add("error");
        msgBox.textContent = err.message;
    }
});

function refreshAll() {
    loadStats();
    loadStudents("all");
}

refreshAll();
