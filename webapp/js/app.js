// Utility functions for authentication and common operations

async function checkAuthAndGetUser() {
    const response = await fetch('/api/auth/check');
    const data = await response.json();
    
    if (!data.loggedIn) {
        window.location.href = 'login.html';
        return null;
    }
    
    return data.user;
}

async function logout() {
    await fetch('/api/auth/logout', {method: 'POST'});
    window.location.href = 'index.html';
}

// Format date
function formatDate(timestamp) {
    const date = new Date(timestamp);
    return date.toLocaleDateString('en-IN', { 
        year: 'numeric', 
        month: 'short', 
        day: 'numeric' 
    });
}

// Show notification
function showNotification(message, type = 'success') {
    const notification = document.createElement('div');
    notification.className = `notification ${type}`;
    notification.textContent = message;
    notification.style.cssText = `
        position: fixed;
        top: 20px;
        right: 20px;
        padding: 15px 25px;
        background: ${type === 'success' ? '#28a745' : '#dc3545'};
        color: white;
        border-radius: 5px;
        box-shadow: 0 5px 15px rgba(0,0,0,0.3);
        z-index: 1000;
        animation: slideIn 0.3s ease;
    `;
    
    document.body.appendChild(notification);
    
    setTimeout(() => {
        notification.remove();
    }, 3000);
}