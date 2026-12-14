let accessToken = null;

// Утилита для запросов
async function apiCall(path, method = 'GET', body = null) {
    const headers = {
        'Content-Type': 'application/json',
        'X-Correlation-Id': crypto.randomUUID()
    };
    if (accessToken) headers['Authorization'] = `Bearer ${accessToken}`;

    const response = await fetch(path, {
        method,
        headers,
        body: body ? JSON.stringify(body) : null
    });

    let data = null;
    try { data = await response.json(); } catch (e) {}
    return { status: response.status, data };
}

// Отображение результата
function showResult(elementId, status, data) {
    const el = document.getElementById(elementId);
    el.style.display = 'block';
    el.className = `result-box ${status >= 200 && status < 300 ? 'success' : 'error'}`;

    if (data && data.code) {
        el.textContent = `${status} ${data.code}: ${data.message}\n(Correlation: ${data.correlationId})`;
    } else {
        el.textContent = `${status}\n${JSON.stringify(data, null, 2)}`;
    }
}

// Логин
document.getElementById('login-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const username = document.getElementById('username').value;
    const password = document.getElementById('password').value;
    const errorDiv = document.getElementById('login-error');

    errorDiv.textContent = '';
    const { status, data } = await apiCall('/api/v1/auth/login', 'POST', { username, password });

    if (status === 200) {
        accessToken = data.accessToken;

        // Переключение экранов
        document.getElementById('login-section').style.display = 'none';
        document.getElementById('auth-section').style.display = 'block';
        document.getElementById('user-info').style.display = 'flex';

        // Заполнение данных
        document.getElementById('display-user').textContent = username;
        document.getElementById('current-user').textContent = username;
        document.getElementById('expires-in').textContent = data.expiresIn;

        // Получение роли
        const me = await apiCall('/api/me');
        if (me.status === 200) {
            const role = me.data.authorities[0].replace('ROLE_', '');
            document.getElementById('current-role').textContent = role;
        }
    } else {
        errorDiv.textContent = data.message || 'Login failed';
    }
});

// Создание задачи
document.getElementById('create-btn').addEventListener('click', async () => {
    const body = { businessKey: `JIRA-${Date.now()}`, title: 'Test issue from UI' };
    const { status, data } = await apiCall('/api/v1/issues', 'POST', body);
    showResult('create-result', status, data);
});

// Закрытие задачи
document.getElementById('close-btn').addEventListener('click', async () => {
    const id = document.getElementById('close-id').value.trim();
    if (!id) {
        alert('Enter issue UUID first');
        return;
    }
    const { status, data } = await apiCall(`/api/v1/issues/${id}/close`, 'POST');
    showResult('close-result', status, data);
});

// Выход
document.getElementById('logout-btn').addEventListener('click', () => {
    accessToken = null;
    document.getElementById('auth-section').style.display = 'none';
    document.getElementById('login-section').style.display = 'block';
    document.getElementById('user-info').style.display = 'none';
    document.getElementById('login-form').reset();
    document.getElementById('create-result').style.display = 'none';
    document.getElementById('close-result').style.display = 'none';
});