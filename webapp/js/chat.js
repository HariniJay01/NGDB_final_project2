// Chat functionality
let currentUser = null;
let currentChatUser = null;
let allConversations = [];
let allUsers = [];
let messagePollingInterval = null;

async function init() {
    currentUser = await checkAuthAndGetUser();
    document.getElementById('userName').textContent = `Hello, ${currentUser.name}`;
    
    loadConversations();
    loadUnreadCount();
    
    // Poll for new messages every 3 seconds
    messagePollingInterval = setInterval(() => {
        if (currentChatUser) {
            loadMessages(currentChatUser.email, false); // Don't scroll on auto-refresh
        }
        loadConversations();
        loadUnreadCount();
    }, 3000);
}

async function loadConversations() {
    const response = await fetch('/api/chat?action=conversations');
    const conversations = await response.json();
    
    allConversations = conversations;
    displayConversations(conversations);
}

function displayConversations(conversations) {
    const container = document.getElementById('conversationsList');
    
    if (conversations.length === 0) {
        container.innerHTML = '<p class="empty-state">No conversations yet. Start a new chat!</p>';
        return;
    }
    
    container.innerHTML = conversations.map(conv => `
        <div class="conversation-item ${currentChatUser && currentChatUser.email === conv.email ? 'active' : ''}" 
             onclick="openChat('${conv.email}', '${conv.name}')">
            <div class="conversation-info">
                <div class="conversation-name">${conv.name}</div>
                <div class="conversation-last-message">${conv.lastMessage}</div>
            </div>
            <div class="conversation-meta">
                <span class="conversation-time">${formatTime(conv.timestamp)}</span>
                ${conv.unreadCount > 0 ? `<span class="unread-badge">${conv.unreadCount}</span>` : ''}
            </div>
        </div>
    `).join('');
}

async function openChat(email, name) {
    currentChatUser = { email, name };
    
    // Update UI
    document.getElementById('noChatSelected').style.display = 'none';
    document.getElementById('chatArea').style.display = 'flex';
    document.getElementById('chatUserName').textContent = name;
    document.getElementById('chatUserEmail').textContent = email;
    
    // Load messages
    await loadMessages(email, true);
    
    // Mark as read
    await fetch('/api/chat', {
        method: 'POST',
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({action: 'markRead', otherEmail: email})
    });
    
    // Update conversations list
    loadConversations();
    loadUnreadCount();
    
    // Focus input
    document.getElementById('messageInput').focus();
}

async function loadMessages(otherEmail, shouldScroll = true) {
    const response = await fetch(`/api/chat?action=messages&with=${otherEmail}`);
    const messages = await response.json();
    
    const container = document.getElementById('messagesContainer');
    
    if (messages.length === 0) {
        container.innerHTML = '<p class="empty-state">No messages yet. Start the conversation!</p>';
        return;
    }
    
    container.innerHTML = messages.map(msg => {
        const isSent = msg.fromEmail === currentUser.email;
        return `
            <div class="message ${isSent ? 'sent' : 'received'}">
                <div class="message-bubble">
                    ${!isSent ? `<div class="message-sender">${msg.fromName}</div>` : ''}
                    <div class="message-text">${escapeHtml(msg.message)}</div>
                    <div class="message-time">${formatTime(msg.timestamp)}</div>
                </div>
            </div>
        `;
    }).join('');
    
    // Scroll to bottom
    if (shouldScroll) {
        container.scrollTop = container.scrollHeight;
    } else {
        // Keep scroll position if auto-refreshing
        const isAtBottom = container.scrollHeight - container.scrollTop === container.clientHeight;
        if (isAtBottom) {
            container.scrollTop = container.scrollHeight;
        }
    }
}

async function sendMessage(event) {
    event.preventDefault();
    
    const input = document.getElementById('messageInput');
    const message = input.value.trim();
    
    if (!message || !currentChatUser) return;
    
    const response = await fetch('/api/chat', {
        method: 'POST',
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({
            action: 'send',
            toEmail: currentChatUser.email,
            message: message
        })
    });
    
    const data = await response.json();
    
    if (data.success) {
        input.value = '';
        await loadMessages(currentChatUser.email, true);
        loadConversations();
    }
}

function closeChat() {
    currentChatUser = null;
    document.getElementById('noChatSelected').style.display = 'flex';
    document.getElementById('chatArea').style.display = 'none';
    loadConversations();
}

async function showNewChatModal() {
    document.getElementById('newChatModal').style.display = 'flex';
    
    const response = await fetch('/api/chat?action=users');
    allUsers = await response.json();
    
    displayUsers(allUsers);
}

function closeNewChatModal() {
    document.getElementById('newChatModal').style.display = 'none';
    document.getElementById('searchUsers').value = '';
}

function displayUsers(users) {
    const container = document.getElementById('usersList');
    
    if (users.length === 0) {
        container.innerHTML = '<p class="empty-state">No other users found.</p>';
        return;
    }
    
    container.innerHTML = users.map(user => `
        <div class="user-item" onclick="startChatWith('${user.email}', '${user.name}')">
            <div class="user-item-name">${user.name}</div>
            <div class="user-item-email">${user.email}</div>
            <span class="user-item-role">${user.role}</span>
        </div>
    `).join('');
}

function startChatWith(email, name) {
    closeNewChatModal();
    openChat(email, name);
}

function filterConversations() {
    const search = document.getElementById('searchConversations').value.toLowerCase();
    const filtered = allConversations.filter(conv => 
        conv.name.toLowerCase().includes(search) || 
        conv.email.toLowerCase().includes(search)
    );
    displayConversations(filtered);
}

function filterUsers() {
    const search = document.getElementById('searchUsers').value.toLowerCase();
    const filtered = allUsers.filter(user => 
        user.name.toLowerCase().includes(search) || 
        user.email.toLowerCase().includes(search)
    );
    displayUsers(filtered);
}

async function loadUnreadCount() {
    const response = await fetch('/api/chat?action=unread');
    const data = await response.json();
    
    const badge = document.getElementById('unreadBadge');
    if (data.count > 0) {
        badge.textContent = data.count;
    } else {
        badge.textContent = '';
    }
}

function formatTime(timestamp) {
    const now = new Date();
    const date = new Date(timestamp);
    const diff = now - date;
    
    // Less than 1 minute
    if (diff < 60000) {
        return 'Just now';
    }
    
    // Less than 1 hour
    if (diff < 3600000) {
        const minutes = Math.floor(diff / 60000);
        return `${minutes}m ago`;
    }
    
    // Today
    if (date.toDateString() === now.toDateString()) {
        return date.toLocaleTimeString('en-US', { hour: '2-digit', minute: '2-digit' });
    }
    
    // Yesterday
    const yesterday = new Date(now);
    yesterday.setDate(yesterday.getDate() - 1);
    if (date.toDateString() === yesterday.toDateString()) {
        return 'Yesterday';
    }
    
    // This week
    if (diff < 604800000) {
        return date.toLocaleDateString('en-US', { weekday: 'short' });
    }
    
    // Older
    return date.toLocaleDateString('en-US', { month: 'short', day: 'numeric' });
}

function escapeHtml(text) {
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

// Cleanup on page unload
window.addEventListener('beforeunload', () => {
    if (messagePollingInterval) {
        clearInterval(messagePollingInterval);
    }
});

// Initialize
init();