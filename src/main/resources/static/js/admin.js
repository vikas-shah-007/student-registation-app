const API_BASE = "/api";
let editingId = null;
let paymentStudentId = null;

async function requestJson(url, options = {}) {
    const response = await fetch(url, options);
    const data = response.status === 204 ? null : await response.json();
    if (!response.ok) {
        const message = data && (data.message || Object.values(data).join(", "));
        throw new Error(message || `Request failed (${response.status})`);
    }
    return data;
}

function formatMoney(value) {
    return new Intl.NumberFormat("en-IN", {
        style: "currency",
        currency: "INR"
    }).format(Number(value || 0));
}

async function loadStats() {
    try {
        const data = await requestJson(`${API_BASE}/admin/stats`);
        document.getElementById("statTotal").textContent = data.totalStudents;
        document.getElementById("statPaid").textContent = data.paidCount;
        document.getElementById("statPartial").textContent = data.partiallyPaidCount;
        document.getElementById("statUnpaid").textContent = data.unpaidCount;
    } catch (err) {
        console.error("Failed to load stats", err);
    }
}

async function loadStudents(filter = "all") {
    const tbody = document.getElementById("studentsBody");
    tbody.innerHTML = '<tr><td colspan="12">Loading...</td></tr>';

    let url = `${API_BASE}/admin/students`;
    if (filter === "paid") url = `${API_BASE}/admin/students/paid`;
    if (filter === "unpaid") url = `${API_BASE}/admin/students/unpaid`;
    if (filter === "partially-paid") url = `${API_BASE}/admin/students/partially-paid`;

    try {
        const students = await requestJson(url);
        tbody.replaceChildren();
        if (students.length === 0) {
            tbody.innerHTML = '<tr><td colspan="12">No students found.</td></tr>';
            return;
        }

        students.forEach(student => {
            const row = document.createElement("tr");
            [
                student.id,
                student.name,
                student.email,
                student.phone,
                `${student.courseName} (${student.courseCode})`,
                formatMoney(student.totalFees),
                formatMoney(student.totalPaid),
                formatMoney(student.remainingBalance),
                `${student.paymentPercentage}%`,
                student.feeStatus,
                new Date(student.registeredAt).toLocaleDateString()
            ].forEach(value => {
                const cell = document.createElement("td");
                cell.textContent = value == null ? "" : value;
                row.appendChild(cell);
            });

            const actions = document.createElement("td");
            actions.className = "row-actions";
            const feeButton = document.createElement("button");
            feeButton.textContent = "Manage Fees";
            feeButton.addEventListener("click", () => openPayments(student.id));
            const editButton = document.createElement("button");
            editButton.className = "secondary";
            editButton.textContent = "Edit";
            editButton.addEventListener("click", () => openEdit(
                student.id, student.name, student.email, student.phone, student.courseCode
            ));
            const deleteButton = document.createElement("button");
            deleteButton.className = "danger";
            deleteButton.textContent = "Delete";
            deleteButton.addEventListener("click", () => deleteStudent(student.id));
            actions.append(feeButton, editButton, deleteButton);
            row.appendChild(actions);
            tbody.appendChild(row);
        });
    } catch (err) {
        const row = document.createElement("tr");
        const cell = document.createElement("td");
        cell.colSpan = 12;
        cell.textContent = err.message;
        row.appendChild(cell);
        tbody.replaceChildren(row);
        console.error(err);
    }
}

async function openPayments(studentId) {
    paymentStudentId = studentId;
    document.getElementById("paymentStudentId").textContent = studentId;
    document.getElementById("paymentCard").style.display = "block";
    document.getElementById("paymentCard").scrollIntoView({ behavior: "smooth" });
    document.getElementById("paymentDate").value = new Date(Date.now() - new Date().getTimezoneOffset() * 60000)
        .toISOString().slice(0, 10);
    await refreshPayments();
}

function closePayments() {
    paymentStudentId = null;
    document.getElementById("paymentCard").style.display = "none";
}

async function refreshPayments() {
    if (paymentStudentId == null) return;
    const message = document.getElementById("paymentMsg");
    message.className = "msg";
    try {
        const [summary, payments] = await Promise.all([
            requestJson(`${API_BASE}/admin/students/${paymentStudentId}/fees`),
            requestJson(`${API_BASE}/admin/students/${paymentStudentId}/payments`)
        ]);
        document.getElementById("feeSummary").textContent =
            `Total fees: ${formatMoney(summary.totalFees)} | Verified: ${formatMoney(summary.totalPaid)} | Pending: ${formatMoney(summary.pendingAmount)} | Remaining: ${formatMoney(summary.remainingBalance)} | ${summary.paymentPercentage}% (${summary.paymentStatus})`;
        renderPayments(payments);
    } catch (err) {
        message.className = "msg error";
        message.textContent = err.message;
    }
}

function renderPayments(payments) {
    const tbody = document.getElementById("paymentsBody");
    tbody.replaceChildren();
    if (payments.length === 0) {
        tbody.innerHTML = '<tr><td colspan="4">No payments recorded.</td></tr>';
        return;
    }

    payments.forEach(payment => {
        const row = document.createElement("tr");
        [formatMoney(payment.amount), payment.paymentDate, payment.status].forEach(value => {
            const cell = document.createElement("td");
            cell.textContent = value;
            row.appendChild(cell);
        });
        const actions = document.createElement("td");
        if (payment.status === "PENDING") {
            const verify = document.createElement("button");
            verify.textContent = "Verify";
            verify.addEventListener("click", () => reviewPayment(payment.id, "verify"));
            const reject = document.createElement("button");
            reject.className = "danger";
            reject.textContent = "Reject";
            reject.addEventListener("click", () => reviewPayment(payment.id, "reject"));
            actions.append(verify, reject);
        } else {
            actions.textContent = "-";
        }
        row.appendChild(actions);
        tbody.appendChild(row);
    });
}

document.getElementById("paymentForm").addEventListener("submit", async event => {
    event.preventDefault();
    const message = document.getElementById("paymentMsg");
    message.className = "msg";
    try {
        await requestJson(`${API_BASE}/admin/students/${paymentStudentId}/payments`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({
                amount: document.getElementById("paymentAmount").value,
                paymentDate: document.getElementById("paymentDate").value,
                idempotencyKey: `${paymentStudentId}-${crypto.randomUUID()}`
            })
        });
        document.getElementById("paymentAmount").value = "";
        await refreshPayments();
        refreshAll();
        message.className = "msg success";
        message.textContent = "Payment recorded and pending admin verification.";
    } catch (err) {
        message.className = "msg error";
        message.textContent = err.message;
    }
});

async function reviewPayment(paymentId, action) {
    const message = document.getElementById("paymentMsg");
    message.className = "msg";
    try {
        await requestJson(`${API_BASE}/admin/payments/${paymentId}/${action}`, { method: "PATCH" });
        await refreshPayments();
        refreshAll();
        message.className = "msg success";
        message.textContent = action === "verify" ? "Payment verified." : "Payment rejected.";
    } catch (err) {
        message.className = "msg error";
        message.textContent = err.message;
    }
}

async function deleteStudent(id) {
    if (!confirm(`Delete student #${id}? This cannot be undone.`)) return;
    try {
        await requestJson(`${API_BASE}/admin/students/${id}`, { method: "DELETE" });
        refreshAll();
    } catch (err) {
        alert(err.message);
    }
}

function openEdit(id, name, email, phone, courseCode) {
    editingId = id;
    document.getElementById("editId").textContent = id;
    document.getElementById("editName").value = name || "";
    document.getElementById("editEmail").value = email || "";
    document.getElementById("editPhone").value = phone || "";
    document.getElementById("editCourseCode").value = courseCode || "";
    document.getElementById("editCard").style.display = "block";
    document.getElementById("editCard").scrollIntoView({ behavior: "smooth" });
}

function closeEdit() {
    editingId = null;
    document.getElementById("editCard").style.display = "none";
}

document.getElementById("editForm").addEventListener("submit", async event => {
    event.preventDefault();
    const message = document.getElementById("editMsg");
    message.className = "msg";
    try {
        await requestJson(`${API_BASE}/admin/students/${editingId}`, {
            method: "PUT",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({
                name: document.getElementById("editName").value,
                email: document.getElementById("editEmail").value,
                phone: document.getElementById("editPhone").value,
                courseCode: document.getElementById("editCourseCode").value
            })
        });
        message.className = "msg success";
        message.textContent = "Student updated successfully.";
        refreshAll();
        setTimeout(closeEdit, 800);
    } catch (err) {
        message.className = "msg error";
        message.textContent = err.message;
    }
});

function refreshAll() {
    loadStats();
    loadStudents("all");
}

refreshAll();
