/**
 * Dashboard JavaScript
 * Handles authentication, API calls, WebSocket connection, and UI updates
 */

const API_BASE_URL = window.location.origin + '/api';
const WS_URL = (window.location.protocol === 'https:' ? 'wss:' : 'ws:') + '//' + window.location.host + '/ws/dashboard';

let jwtToken = null;
let currentUsername = null;
let currentRole = null;
let websocket = null;
let currentPage = 0;
let pageSize = 20;
let allSales = [];

// ====================================
// Initialization
// ====================================

document.addEventListener('DOMContentLoaded', function() {
    // Check if user is already authenticated (from localStorage)
    const savedToken = localStorage.getItem('jwtToken');
    if (savedToken) {
        jwtToken = savedToken;
        currentUsername = localStorage.getItem('username');
        currentRole = localStorage.getItem('role');
        showDashboard();
        loadTodaysSales();
        connectWebSocket();
    }

    // Event Listeners - Auth
    document.getElementById('login-form').addEventListener('submit', handleLogin);
    document.getElementById('logout-btn').addEventListener('click', handleLogout);
    document.getElementById('forgot-password-link').addEventListener('click', showForgotPasswordModal);
    document.getElementById('reset-request-form').addEventListener('submit', handleResetRequest);
    document.getElementById('reset-password-form').addEventListener('submit', handlePasswordReset);

    // Event Listeners - Dashboard
    document.getElementById('view-type').addEventListener('change', handleViewTypeChange);
    document.getElementById('filter-btn').addEventListener('click', handleDateRangeFilter);
    document.getElementById('filter-till-btn').addEventListener('click', handleTillFilter);
    document.getElementById('refresh-btn').addEventListener('click', loadTodaysSales);
    document.getElementById('prev-page-btn').addEventListener('click', prevPage);
    document.getElementById('next-page-btn').addEventListener('click', nextPage);
});

// ====================================
// Authentication Functions
// ====================================

async function handleLogin(e) {
    e.preventDefault();

    const username = document.getElementById('username').value;
    const password = document.getElementById('password').value;

    const authError = document.getElementById('auth-error');
    const authSuccess = document.getElementById('auth-success');

    try {
        authError.classList.remove('show');
        authSuccess.classList.remove('show');

        const response = await fetch(`${API_BASE_URL}/auth/login`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({ username, password })
        });

        const data = await response.json();

        if (!response.ok) {
            throw new Error(data.message || 'Login failed');
        }

        // Store token and user info
        jwtToken = data.token;
        currentUsername = data.username;
        currentRole = data.role;

        localStorage.setItem('jwtToken', jwtToken);
        localStorage.setItem('username', currentUsername);
        localStorage.setItem('role', currentRole);

        authSuccess.textContent = '✓ Login successful!';
        authSuccess.classList.add('show');

        // Show dashboard after 1 second
        setTimeout(() => {
            showDashboard();
            loadTodaysSales();
            connectWebSocket();
        }, 1000);

    } catch (error) {
        authError.textContent = '✗ ' + error.message;
        authError.classList.add('show');
        console.error('Login error:', error);
    }
}

// ====================================
// Forgot Password Functions
// ====================================

function showForgotPasswordModal(e) {
    e.preventDefault();
    document.getElementById('forgot-password-modal').style.display = 'flex';
    document.getElementById('reset-step-1').style.display = 'block';
    document.getElementById('reset-step-2').style.display = 'none';
    document.getElementById('reset-username').value = '';
    document.getElementById('reset-code').value = '';
    document.getElementById('new-password').value = '';
    document.getElementById('confirm-password').value = '';
}

function closeForgotPasswordModal() {
    document.getElementById('forgot-password-modal').style.display = 'none';
}

async function handleResetRequest(e) {
    e.preventDefault();
    
    const username = document.getElementById('reset-username').value;
    const resetError = document.getElementById('reset-error');
    const resetSuccess = document.getElementById('reset-success');

    try {
        resetError.classList.remove('show');
        resetSuccess.classList.remove('show');

        const response = await fetch(`${API_BASE_URL}/auth/request-password-reset`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({ username })
        });

        const data = await response.json();

        if (!response.ok) {
            throw new Error(data.message || 'Failed to request password reset');
        }

        resetSuccess.textContent = '✓ ' + data.message + ' Check your email for the reset code.';
        resetSuccess.classList.add('show');

        // Move to step 2 after 2 seconds
        setTimeout(() => {
            document.getElementById('reset-step-1').style.display = 'none';
            document.getElementById('reset-step-2').style.display = 'block';
        }, 2000);

    } catch (error) {
        resetError.textContent = '✗ ' + error.message;
        resetError.classList.add('show');
        console.error('Reset request error:', error);
    }
}

async function handlePasswordReset(e) {
    e.preventDefault();

    const resetCode = document.getElementById('reset-code').value;
    const newPassword = document.getElementById('new-password').value;
    const confirmPassword = document.getElementById('confirm-password').value;
    const resetError2 = document.getElementById('reset-error-2');
    const resetSuccess2 = document.getElementById('reset-success-2');

    try {
        resetError2.classList.remove('show');
        resetSuccess2.classList.remove('show');

        if (newPassword !== confirmPassword) {
            throw new Error('Passwords do not match');
        }

        if (newPassword.length < 6) {
            throw new Error('Password must be at least 6 characters long');
        }

        const response = await fetch(`${API_BASE_URL}/auth/reset-password`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({
                resetCode,
                newPassword
            })
        });

        const data = await response.json();

        if (!response.ok) {
            throw new Error(data.message || 'Failed to reset password');
        }

        resetSuccess2.textContent = '✓ Password reset successful! Redirecting to login...';
        resetSuccess2.classList.add('show');

        // Close modal and reset after 2 seconds
        setTimeout(() => {
            closeForgotPasswordModal();
            document.getElementById('reset-step-1').style.display = 'block';
            document.getElementById('reset-step-2').style.display = 'none';
            document.getElementById('reset-request-form').reset();
            document.getElementById('reset-password-form').reset();
        }, 2000);

    } catch (error) {
        resetError2.textContent = '✗ ' + error.message;
        resetError2.classList.add('show');
        console.error('Password reset error:', error);
    }
}

function handleLogout() {
    if (confirm('Are you sure you want to logout?')) {
        jwtToken = null;
        currentUsername = null;
        currentRole = null;
        localStorage.removeItem('jwtToken');
        localStorage.removeItem('username');
        localStorage.removeItem('role');
        
        if (websocket) {
            websocket.close();
        }

        showAuthSection();
        document.getElementById('login-form').reset();
    }
}

function showAuthSection() {
    document.getElementById('auth-section').style.display = 'flex';
    document.getElementById('dashboard-section').style.display = 'none';
}

function showDashboard() {
    document.getElementById('auth-section').style.display = 'none';
    document.getElementById('dashboard-section').style.display = 'block';
    document.getElementById('user-info').textContent = `👤 ${currentUsername} (${currentRole})`;
}

// ====================================
// API Functions
// ====================================

async function apiCall(endpoint, options = {}) {
    const headers = {
        'Content-Type': 'application/json',
        ...options.headers
    };

    if (jwtToken) {
        headers['Authorization'] = `Bearer ${jwtToken}`;
    }

    try {
        const response = await fetch(`${API_BASE_URL}${endpoint}`, {
            ...options,
            headers
        });

        if (response.status === 401) {
            // Token expired or invalid
            handleLogout();
            throw new Error('Session expired. Please login again.');
        }

        // Check if response has content
        const contentLength = response.headers.get('content-length');
        if (!response.ok && contentLength === '0') {
            throw new Error(`Server error: ${response.status} - ${response.statusText}`);
        }

        let data;
        try {
            const text = await response.text();
            if (!text) {
                throw new Error(`Empty response from server: ${response.status}`);
            }
            data = JSON.parse(text);
        } catch (jsonError) {
            console.error('JSON Parse Error:', jsonError);
            console.error('Response status:', response.status);
            throw new Error(`Server returned invalid response: ${response.status}`);
        }

        if (!response.ok) {
            throw new Error(data.message || `API Error: ${response.status}`);
        }

        return data;

    } catch (error) {
        console.error('API Error:', error);
        throw error;
    }
}

// ====================================
// Dashboard Functions
// ====================================

async function loadTodaysSales() {
    try {
        const data = await apiCall('/dashboard/today');
        allSales = data.data || [];
        currentPage = 0;
        displaySalesTable();
        updateSummary();
    } catch (error) {
        console.error('Error loading sales:', error);
        alert('Failed to load sales: ' + error.message);
    }
}

async function loadLatestSales() {
    try {
        const data = await apiCall('/sales/latest/50');
        allSales = data.data || [];
        currentPage = 0;
        displaySalesTable();
    } catch (error) {
        console.error('Error loading sales:', error);
        alert('Failed to load sales: ' + error.message);
    }
}

async function loadSalesByDateRange() {
    const startDate = document.getElementById('start-date').value;
    const endDate = document.getElementById('end-date').value;

    if (!startDate || !endDate) {
        alert('Please select both start and end dates');
        return;
    }

    try {
        const data = await apiCall(`/dashboard/range?startDate=${startDate}&endDate=${endDate}`);
        allSales = data.data || [];
        currentPage = 0;
        displaySalesTable();
    } catch (error) {
        console.error('Error loading sales:', error);
        alert('Failed to load sales: ' + error.message);
    }
}

async function loadSalesByTill() {
    const tillId = document.getElementById('till-select').value;

    if (!tillId) {
        alert('Please enter a till ID');
        return;
    }

    try {
        const data = await apiCall(`/dashboard/till/${tillId}`);
        allSales = data.data || [];
        currentPage = 0;
        displaySalesTable();
    } catch (error) {
        console.error('Error loading sales:', error);
        alert('Failed to load sales: ' + error.message);
    }
}

async function updateSummary() {
    try {
        const data = await apiCall('/dashboard/summary');
        const summary = data.data;

        document.getElementById('total-sales').textContent = summary.totalSales;
        document.getElementById('total-amount').textContent = 'KES ' + formatNumber(summary.totalAmount);
        document.getElementById('total-items').textContent = summary.totalItems;
        document.getElementById('avg-transaction').textContent = 'KES ' + formatNumber(summary.averageTransaction);

    } catch (error) {
        console.error('Error updating summary:', error);
    }
}

function displaySalesTable() {
    const tbody = document.getElementById('sales-tbody');
    const start = currentPage * pageSize;
    const end = start + pageSize;
    const pageSales = allSales.slice(start, end);

    if (pageSales.length === 0) {
        tbody.innerHTML = '<tr><td colspan="9" class="empty-message">No sales to display</td></tr>';
        return;
    }

    tbody.innerHTML = pageSales.map((sale, index) => {
        const paymentMethod = formatTextValue(sale.paymentMethod || sale.payment);
        const customerName = formatTextValue(sale.customerName);
        const operatorId = formatTextValue(sale.operatorId || sale.operator);
        const productNames = formatProductNames(sale);

        return `
            <tr class="${index === 0 ? 'new-row' : ''}">
                <td>${formatTextValue(sale.saleId)}</td>
                <td>${formatDateTime(sale.createdAt)}</td>
                <td>${formatTextValue(sale.tillId)}</td>
                <td>${formatNumber(sale.totalAmount)}</td>
                <td>${sale.itemsCount ?? '-'}</td>
                <td>${productNames}</td>
                <td>${paymentMethod}</td>
                <td>${customerName}</td>
                <td>${operatorId}</td>
            </tr>
        `;
    }).join('');

    updatePaginationInfo();
}

function updatePaginationInfo() {
    const totalPages = Math.ceil(allSales.length / pageSize);
    document.getElementById('page-info').textContent = `Page ${currentPage + 1} of ${Math.max(1, totalPages)}`;
    
    document.getElementById('prev-page-btn').disabled = currentPage === 0;
    document.getElementById('next-page-btn').disabled = (currentPage + 1) * pageSize >= allSales.length;
}

function prevPage() {
    if (currentPage > 0) {
        currentPage--;
        displaySalesTable();
        window.scrollTo(0, 0);
    }
}

function nextPage() {
    if ((currentPage + 1) * pageSize < allSales.length) {
        currentPage++;
        displaySalesTable();
        window.scrollTo(0, 0);
    }
}

// ====================================
// View Type Handler
// ====================================

function handleViewTypeChange(e) {
    const viewType = e.target.value;

    // Hide all optional controls
    document.getElementById('date-range-group').style.display = 'none';
    document.getElementById('till-group').style.display = 'none';

    // Show relevant controls and load data
    switch (viewType) {
        case 'today':
            loadTodaysSales();
            break;
        case 'latest':
            loadLatestSales();
            break;
        case 'range':
            document.getElementById('date-range-group').style.display = 'flex';
            break;
        case 'till':
            document.getElementById('till-group').style.display = 'flex';
            break;
    }
}

function handleDateRangeFilter() {
    loadSalesByDateRange();
}

function handleTillFilter() {
    loadSalesByTill();
}

// ====================================
// WebSocket Connection
// ====================================

function connectWebSocket() {
    try {
        websocket = new WebSocket(WS_URL);

        websocket.onopen = function() {
            console.log('WebSocket connected');
            updateConnectionStatus(true);
        };

        websocket.onmessage = function(event) {
            const message = JSON.parse(event.data);

            if (message.type === 'SALE_UPDATE') {
                handleNewSale(message.data);
            } else if (message.type === 'CONNECTED') {
                console.log('Connected to sales dashboard');
            }
        };

        websocket.onerror = function(error) {
            console.error('WebSocket error:', error);
            updateConnectionStatus(false);
        };

        websocket.onclose = function() {
            console.log('WebSocket disconnected');
            updateConnectionStatus(false);
            // Attempt to reconnect after 5 seconds
            setTimeout(connectWebSocket, 5000);
        };

    } catch (error) {
        console.error('Error connecting to WebSocket:', error);
        updateConnectionStatus(false);
    }
}

function handleNewSale(sale) {
    console.log('New sale received:', sale);
    
    // Add to the beginning of sales array
    allSales.unshift(sale);

    // Reset pagination
    currentPage = 0;

    // Refresh display
    displaySalesTable();

    // Show update indicator
    const indicator = document.getElementById('update-indicator');
    indicator.style.display = 'inline-block';
    setTimeout(() => {
        indicator.style.display = 'none';
    }, 3000);

    // Update summary
    updateSummary();

    // Play notification sound (optional)
    playNotificationSound();
}

function updateConnectionStatus(isConnected) {
    const statusIndicator = document.getElementById('connection-status');
    if (isConnected) {
        statusIndicator.textContent = '● Connected';
        statusIndicator.classList.remove('disconnected');
        statusIndicator.classList.add('connected');
    } else {
        statusIndicator.textContent = '● Disconnected';
        statusIndicator.classList.remove('connected');
        statusIndicator.classList.add('disconnected');
    }
}

// ====================================
// Utility Functions
// ====================================

function formatNumber(number) {
    if (number === null || number === undefined) return '0';
    return parseFloat(number).toLocaleString('en-KE', {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    });
}

function formatDateTime(dateString) {
    if (!dateString) return '-';
    const date = new Date(dateString);
    return date.toLocaleString('en-KE', {
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit',
        second: '2-digit'
    });
}

function formatTextValue(value) {
    if (value === null || value === undefined) {
        return '-';
    }
    const text = value.toString().trim();
    return text.length > 0 ? text : '-';
}

function formatProductNames(sale) {
    if (sale.itemNames && sale.itemNames.trim().length > 0) {
        return sale.itemNames;
    }

    if (sale.itemsJson) {
        try {
            const parsed = typeof sale.itemsJson === 'string' ? JSON.parse(sale.itemsJson) : sale.itemsJson;
            if (Array.isArray(parsed) && parsed.length > 0) {
                const names = parsed
                    .map(item => item.name || item.productName || item.sku || null)
                    .filter(Boolean)
                    .map(name => name.toString().trim())
                    .filter(name => name.length > 0);

                if (names.length > 0) {
                    return names.length <= 3
                        ? names.join(', ')
                        : `${names.slice(0, 3).join(', ')} +${names.length - 3} more`;
                }
            }
        } catch (error) {
            console.warn('Unable to parse itemsJson for sale:', sale.saleId, error);
        }
    }

    return '-';
}

function playNotificationSound() {
    // Create a simple beep sound using Web Audio API
    try {
        const audioContext = new (window.AudioContext || window.webkitAudioContext)();
        const oscillator = audioContext.createOscillator();
        const gainNode = audioContext.createGain();

        oscillator.connect(gainNode);
        gainNode.connect(audioContext.destination);

        oscillator.frequency.value = 1000;
        oscillator.type = 'sine';

        gainNode.gain.setValueAtTime(0.3, audioContext.currentTime);
        gainNode.gain.exponentialRampToValueAtTime(0.01, audioContext.currentTime + 0.5);

        oscillator.start(audioContext.currentTime);
        oscillator.stop(audioContext.currentTime + 0.5);
    } catch (error) {
        console.log('Could not play notification sound:', error);
    }
}
