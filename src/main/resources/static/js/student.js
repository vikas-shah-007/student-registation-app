// Base URL for the API - same origin since the frontend is served by Spring Boot itself
const API_BASE = "/api";

// ---- Load course dropdown from GET /api/courses ----
async function loadCourses() {
    const select = document.getElementById("courseCode");
    try {
        const res = await fetch(`${API_BASE}/courses`);
        const courses = await res.json();
        select.innerHTML = '<option value="">-- Select a course --</option>';
        courses.forEach(course => {
            const opt = document.createElement("option");
            opt.value = course.code;
            opt.textContent = `${course.name} (${course.code}) - ₹${course.fees}`;
            select.appendChild(opt);
        });
    } catch (err) {
        select.innerHTML = '<option value="">Failed to load courses</option>';
        console.error("Error loading courses:", err);
    }
}

// ---- Handle registration form submit -> POST /api/students/register ----
document.getElementById("registerForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    const msgBox = document.getElementById("registerMsg");
    msgBox.className = "msg";
    msgBox.textContent = "";

    const payload = {
        name: document.getElementById("name").value,
        email: document.getElementById("email").value,
        phone: document.getElementById("phone").value,
        courseCode: document.getElementById("courseCode").value
    };

    try {
        const res = await fetch(`${API_BASE}/students/register`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload)
        });

        const data = await res.json();

        if (!res.ok) {
            // Validation errors come back as a field->message map;
            // other errors come back as {status, message, timestamp}
            const errorText = data.message || Object.values(data).join(", ");
            throw new Error(errorText);
        }

        msgBox.classList.add("success");
        msgBox.textContent = `Registered successfully! Your Student ID is ${data.id}. Save this ID to check your status later.`;
        document.getElementById("registerForm").reset();
        loadCourses();
    } catch (err) {
        msgBox.classList.add("error");
        msgBox.textContent = err.message;
    }
});

// ---- Check status -> GET /api/students/{id} ----
document.getElementById("lookupBtn").addEventListener("click", async () => {
    const id = document.getElementById("lookupId").value.trim();
    const resultBox = document.getElementById("statusResult");
    resultBox.className = "msg";

    if (!id) {
        resultBox.classList.add("error");
        resultBox.textContent = "Please enter a Student ID.";
        return;
    }

    try {
        const res = await fetch(`${API_BASE}/students/${id}`);
        const data = await res.json();

        if (!res.ok) {
            throw new Error(data.message || "Student not found");
        }

        resultBox.classList.add("success");
        resultBox.textContent =
            `${data.name} | Course: ${data.courseName} | Fee Status: ${data.feeStatus} | Registered: ${new Date(data.registeredAt).toLocaleString()}`;
    } catch (err) {
        resultBox.classList.add("error");
        resultBox.textContent = err.message;
    }
});

loadCourses();
