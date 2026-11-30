import { useEffect, useState } from 'react'
import {
    getWorkOrders,
    getWorkOrder,
    createWorkOrder,
    assignWorkOrder,
    transitionWorkOrder,
} from '../api'

import WorkOrderList from './WorkOrderList'
import WorkOrderDetail from './WorkOrderDetail'
import CreateWorkOrder from './CreateWorkOrder'

const statuses = [
    'OPEN',
    'ASSIGNED',
    'IN_PROGRESS',
    'RESOLVED',
    'CLOSED',
    'CANCELLED',
]

function getErrorMessage(error) {
    switch (error.status) {
        case 400:
            return error.message || 'Invalid request.'
        case 403:
            return 'You do not have permission to perform this action.'
        case 404:
            return 'The requested work order was not found.'
        case 409:
            return error.message || 'Invalid status transition.'
        default:
            return error.status >= 500
                ? 'Server unavailable. Please try again later.'
                : error.message
    }
}

export default function Dashboard({ session, onLogout }) {
    const [orders, setOrders] = useState([])
    const [selectedOrder, setSelectedOrder] = useState(null)
    const [creating, setCreating] = useState(false)
    const [loading, setLoading] = useState(true)
    const [busy, setBusy] = useState(false)
    const [error, setError] = useState('')
    const [search, setSearch] = useState('')
    const [statusFilter, setStatusFilter] = useState('ALL')

    useEffect(() => {
        let active = true

        getWorkOrders(session.token)
            .then(data => {
                if (active) setOrders(data)
            })
            .catch(error => {
                if (!active) return

                if (error.status === 401) {
                    onLogout()
                } else {
                    setError(getErrorMessage(error))
                }
            })
            .finally(() => {
                if (active) setLoading(false)
            })

        return () => {
            active = false
        }
    }, [session.token, onLogout])

    function handleError(error) {
        if (error.status === 401) {
            onLogout()
        } else {
            setError(getErrorMessage(error))
        }
    }

    async function handleSelect(id) {
        setBusy(true)
        setError('')

        try {
            const order = await getWorkOrder(session.token, id)
            setSelectedOrder(order)
            setCreating(false)
        } catch (error) {
            handleError(error)
        } finally {
            setBusy(false)
        }
    }

    async function handleRefresh() {
        setBusy(true)
        setError('')

        try {
            const data = await getWorkOrders(session.token)
            setOrders(data)

            setSelectedOrder(previous =>
                data.find(order => order.id === previous?.id) || null
            )
        } catch (error) {
            handleError(error)
        } finally {
            setBusy(false)
        }
    }

    async function handleCreate(title, description) {
        setBusy(true)
        setError('')

        try {
            const order = await createWorkOrder(
                session.token,
                title,
                description
            )

            setOrders(previous => [order, ...previous])
            setSelectedOrder(order)
            setCreating(false)
            setSearch('')
            setStatusFilter('ALL')
        } catch (error) {
            handleError(error)
        } finally {
            setBusy(false)
        }
    }

    function updateOrder(updated) {
        setOrders(previous =>
            previous.map(order =>
                order.id === updated.id ? updated : order
            )
        )

        setSelectedOrder(updated)
    }

    async function handleAssign(id, assignedTo) {
        setBusy(true)
        setError('')

        try {
            const updated = await assignWorkOrder(
                session.token,
                id,
                assignedTo
            )

            updateOrder(updated)
        } catch (error) {
            handleError(error)
        } finally {
            setBusy(false)
        }
    }

    async function handleTransition(id, action) {
        setBusy(true)
        setError('')

        try {
            const updated = await transitionWorkOrder(
                session.token,
                id,
                action
            )

            updateOrder(updated)
        } catch (error) {
            handleError(error)
        } finally {
            setBusy(false)
        }
    }

    const filteredOrders = orders
        .filter(order => {
            const matchesSearch = [
                order.title,
                order.description,
                order.assignedTo || '',
            ].some(value =>
                value.toLowerCase().includes(search.toLowerCase())
            )

            const matchesStatus =
                statusFilter === 'ALL' ||
                order.status === statusFilter

            return matchesSearch && matchesStatus
        })
        .sort((a, b) => b.createdAt.localeCompare(a.createdAt))

    return (
        <main className="dashboard">
            <header className="dashboard-header">
                <h1>OpsFlow</h1>

                <div className="user-session">
                    <div>
                        <strong>{session.username}</strong>
                        <small>
                            {session.roles
                                .map(role => role.replace('ROLE_', ''))
                                .join(', ')}
                        </small>
                    </div>

                    <button
                        className="secondary-button"
                        onClick={onLogout}
                    >
                        Logout
                    </button>
                </div>
            </header>

            <section className="dashboard-intro">
                <h2>Work Orders</h2>
                <p>Manage and monitor your operational tasks.</p>
            </section>

            <section className="stats-grid">
                <div className="stat-card">
                    <span>Total orders</span>
                    <strong>{orders.length}</strong>
                </div>

                {statuses.map(status => (
                    <div className="stat-card" key={status}>
                        <span>{status.replaceAll('_', ' ')}</span>
                        <strong>
                            {orders.filter(order => order.status === status).length}
                        </strong>
                    </div>
                ))}
            </section>

            {error && (
                <div className="error-banner" role="alert">
                    <span>{error}</span>
                    <button onClick={() => setError('')}>
                        Dismiss
                    </button>
                </div>
            )}

            <section className="dashboard-toolbar">
                <input
                    aria-label="Search work orders"
                    placeholder="Search work orders..."
                    value={search}
                    onChange={event => setSearch(event.target.value)}
                />

                <select
                    aria-label="Filter by status"
                    value={statusFilter}
                    onChange={event => setStatusFilter(event.target.value)}
                >
                    <option value="ALL">All statuses</option>

                    {statuses.map(status => (
                        <option key={status} value={status}>
                            {status.replaceAll('_', ' ')}
                        </option>
                    ))}
                </select>

                <button
                    className="secondary-button"
                    disabled={busy || loading}
                    onClick={handleRefresh}
                >
                    Refresh
                </button>

                <button
                    disabled={busy || loading}
                    onClick={() => {
                        setCreating(true)
                        setSelectedOrder(null)
                        setError('')
                    }}
                >
                    + New order
                </button>
            </section>

            <div className="dashboard-content">
                <section>
                    <h3>Orders ({filteredOrders.length})</h3>

                    {loading ? (
                        <p role="status">Loading work orders...</p>
                    ) : (
                        <fieldset disabled={busy} className="list-fieldset">
                            <WorkOrderList
                                orders={filteredOrders}
                                selectedId={selectedOrder?.id}
                                onSelect={handleSelect}
                            />
                        </fieldset>
                    )}
                </section>

                <section>
                    <h3>Order details</h3>

                    {creating ? (
                        <CreateWorkOrder
                            onCreate={handleCreate}
                            onCancel={() => setCreating(false)}
                            busy={busy}
                        />
                    ) : selectedOrder ? (
                        <WorkOrderDetail
                            key={selectedOrder.id}
                            order={selectedOrder}
                            roles={session.roles}
                            onAssign={handleAssign}
                            onTransition={handleTransition}
                            busy={busy}
                        />
                    ) : (
                        <div className="panel empty-state">
                            Select a work order to view its details.
                        </div>
                    )}
                </section>
            </div>
        </main>
    )
}