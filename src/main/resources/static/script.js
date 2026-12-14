let accessToken = null;

async function apiCall(path, method = 'GET', body = null) {
    const headers = { 'Content-Type': 'application/json', 'X-Correlation-Id': crypto.randomUUID() };
    if (accessToken) headers['Authorization'] = `Bearer ${accessToken}`;
    const response = await fetch(path, { method, headers, body: body ? JSON.stringify(body) : null });
    let data = null;
    try { data = await response.json(); } catch (e) {}
    return { status: response.status, data };
}

document.getElementById('login-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const username = document.getElementById('username').value;
    const password = document.getElementById('password').value;
    const { status, data } = await apiCall('/api/v1/auth/login', 'POST', { username, password });
    if (status === 200) {
        accessToken = data.accessToken;
        document.getElementById('login-section').style.display = 'none';
        document.getElementById('auth-section').style.display = 'block';
        document.getElementById('current-user').textContent = username;
        document.getElementById('expires-in').textContent = data.expiresIn;
        const me = await apiCall('/api/me');
        if (me.status === 200) document.getElementById('current-role').textContent = me.data.authorities.join(', ');
    } else {
        document.getElementById('login-error').textContent = `${data.code}: ${data.message}`;
    }
});

document.getElementById('create-btn').addEventListener('click', async () => {
    const body = { businessKey: `JIRA-${Date.now()}`, title: 'Test issue' };
    const { status, data } = await apiCall('/api/v1/issues', 'POST', body);
    document.getElementById('create-result').textContent = `${status} ${JSON.stringify(data)}`;
});

document.getElementById('close-btn').addEventListener('click', async () => {
    const id = document.getElementById('close-id').value.trim();
    const { status, data } = await apiCall(`/api/v1/issues/${id}/close`, 'POST');
    document.getElementById('close-result').textContent = `${status} ${JSON.stringify(data)}`;
});

document.getElementById('logout-btn').addEventListener('click', () => {
    accessToken = null;
    document.getElementById('auth-section').style.display = 'none';
    document.getElementById('login-section').style.display = 'block';
});