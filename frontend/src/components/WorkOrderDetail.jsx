import { useState } from 'react'
import StatusBadge from './StatusBadge'

export default function WorkOrderDetail({
                                            order,
                                            roles,
                                            onAssign,
                                            onTransition,
                                            busy,
                                        }) {
    const [assignedTo, setAssignedTo] = useState('')

    const canManage =
        roles.includes('ROLE_ADMIN') ||
        roles.includes('ROLE_SUPERVISOR')

    const canCancel =
        canManage &&
        ['OPEN', 'ASSIGNED', 'IN_PROGRESS'].includes(order.status)

    function handleAssign(event) {
        event.preventDefault()
        onAssign(order.id, assignedTo.trim())
    }

    return (
        <section className="panel order-detail">
            <div className="detail-heading">
                <h2>{order.title}</h2>
                <StatusBadge status={order.status} />
            </div>

            <p className="order-description">{order.description}</p>

            <dl className="order-metadata">
                <dt>Order ID</dt>
                <dd>{order.id}</dd>

                <dt>Assigned to</dt>
                <dd>{order.assignedTo || 'Unassigned'}</dd>

                <dt>Created at</dt>
                <dd>{new Date(order.createdAt).toLocaleString()}</dd>
            </dl>

            {order.status === 'OPEN' && canManage && (
                <form className="assignment-form" onSubmit={handleAssign}>
                    <label htmlFor="assignedTo">Assign to</label>

                    <input
                        id="assignedTo"
                        value={assignedTo}
                        onChange={event => setAssignedTo(event.target.value)}
                        maxLength={255}
                        required
                    />

                    <button
                        type="submit"
                        disabled={busy || !assignedTo.trim()}
                    >
                        Assign order
                    </button>
                </form>
            )}

            <div className="order-actions">
                {order.status === 'ASSIGNED' && (
                    <button
                        disabled={busy}
                        onClick={() => onTransition(order.id, 'inprogress')}
                    >
                        Start work
                    </button>
                )}

                {order.status === 'IN_PROGRESS' && (
                    <button
                        disabled={busy}
                        onClick={() => onTransition(order.id, 'resolve')}
                    >
                        Resolve order
                    </button>
                )}

                {order.status === 'RESOLVED' && canManage && (
                    <>
                        <button
                            disabled={busy}
                            onClick={() => onTransition(order.id, 'close')}
                        >
                            Close order
                        </button>

                        <button
                            className="secondary-button"
                            disabled={busy}
                            onClick={() => onTransition(order.id, 'reopen')}
                        >
                            Reopen order
                        </button>
                    </>
                )}

                {canCancel && (
                    <button
                        className="danger-button"
                        disabled={busy}
                        onClick={() => {
                            if (window.confirm('Cancel this work order?')) {
                                onTransition(order.id, 'cancel')
                            }
                        }}
                    >
                        Cancel order
                    </button>
                )}
            </div>

            {busy && <p role="status">Processing...</p>}
        </section>
    )
}