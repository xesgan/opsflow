import { useState } from 'react'

export default function CreateWorkOrder({ onCreate, onCancel, busy }) {
    const [title, setTitle] = useState('')
    const [description, setDescription] = useState('')

    function handleSubmit(event) {
        event.preventDefault()
        onCreate(title.trim(), description.trim())
    }

    return (
        <form className="panel order-form" onSubmit={handleSubmit}>
            <h2>New work order</h2>

            <label htmlFor="title">Title</label>
            <input
                id="title"
                value={title}
                onChange={event => setTitle(event.target.value)}
                maxLength={255}
                required
            />

            <label htmlFor="description">Description</label>
            <textarea
                id="description"
                value={description}
                onChange={event => setDescription(event.target.value)}
                maxLength={255}
                rows={4}
                required
            />

            <div className="form-actions">
                <button
                    type="button"
                    className="secondary-button"
                    onClick={onCancel}
                    disabled={busy}
                >
                    Cancel
                </button>

                <button
                    type="submit"
                    disabled={busy || !title.trim() || !description.trim()}
                >
                    {busy ? 'Creating...' : 'Create order'}
                </button>
            </div>
        </form>
    )
}