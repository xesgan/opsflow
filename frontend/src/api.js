export async function apiRequest(
    path,
    { method = 'GET', body, token } = {}
) {
    const headers = {
        Accept: 'application/json',
    }

    if (body !== undefined) {
        headers['Content-Type'] = 'application/json'
    }

    if (token) {
        headers.Authorization = `Bearer ${token}`
    }

    const response = await fetch(`/api${path}`, {
        method,
        headers,
        body: body !== undefined
            ? JSON.stringify(body)
            : undefined,
    })

    const data = await response.json().catch(() => null)

    if (!response.ok) {
        const error = new Error(
            data?.detail || `HTTP error ${response.status}`
        )

        error.status = response.status
        error.details = data

        throw error
    }

    return data
}

export function login(username, password) {
    return apiRequest('/auth/login', {
        method: 'POST',
        body: { username, password },
    })
}

export function getWorkOrders(token) {
    return apiRequest('/work-orders', { token })
}

export function getWorkOrder(token, id) {
    return apiRequest(`/work-orders/${id}`, { token })
}

export function createWorkOrder(token, title, description) {
    return apiRequest('/work-orders', {
        method: 'POST',
        token,
        body: { title, description },
    })
}

export function assignWorkOrder(token, id, assignedTo) {
    return apiRequest(`/work-orders/${id}/assignment`, {
        method: 'PATCH',
        token,
        body: { assignedTo },
    })
}

export function transitionWorkOrder(token, id, action) {
    return apiRequest(`/work-orders/${id}/${action}`, {
        method: 'PATCH',
        token,
    })
}