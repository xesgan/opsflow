import StatusBadge from './StatusBadge'

export default function WorkOrderList({ orders, onSelect, selectedId }) {
    if (orders.length === 0) {
        return (
            <div className="panel empty-state">
                No work orders found.
            </div>
        )
    }

    return (
        <div className="order-list">
            {orders.map(order => (
                <button
                    type="button"
                    key={order.id}
                    className={`order-row ${selectedId === order.id ? 'selected' : ''}`}
                    onClick={() => onSelect(order.id)}
                >
                    <div className="order-summary">
                        <strong>{order.title}</strong>
                        <span>{order.assignedTo || 'Unassigned'}</span>
                    </div>

                    <StatusBadge status={order.status} />
                </button>
            ))}
        </div>
    )
}