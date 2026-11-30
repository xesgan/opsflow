export function decodeToken(token) {
    const payload = token.split('.')[1]

    const base64 = payload
        .replace(/-/g, '+')
        .replace(/_/g, '/')

    const bytes = Uint8Array.from(
        atob(base64),
        character => character.charCodeAt(0)
    )

    return JSON.parse(new TextDecoder().decode(bytes))
}