// Decodes Base64 and Base64url (padding optional) in the browser, and encodes text back.

function decodeBase64(text) {
    let value = text.replace(/\s+/g, '').replace(/-/g, '+').replace(/_/g, '/').replace(/=+$/, '');
    if (!/^[A-Za-z0-9+/]*$/.test(value) || value.length % 4 === 1) {
        return null;
    }
    value += '='.repeat((4 - value.length % 4) % 4);
    const binary = atob(value);
    return Uint8Array.from(binary, c => c.charCodeAt(0));
}

function encodeBase64(bytes, urlSafe) {
    const encoded = btoa(Array.from(bytes, b => String.fromCharCode(b)).join(''));
    return urlSafe ? encoded.replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '') : encoded;
}

function toHex(bytes) {
    return Array.from(bytes, b => b.toString(16).padStart(2, '0')).join(' ');
}

document.addEventListener('DOMContentLoaded', () => {
    const encoded = document.getElementById('encoded');
    const decoded = document.getElementById('decoded');
    const hex = document.getElementById('hex');
    const status = document.getElementById('encodedStatus');
    const urlSafe = document.getElementById('urlSafe');

    const showDecoded = () => {
        const bytes = decodeBase64(encoded.value);
        if (bytes === null) {
            status.textContent = 'This is not valid Base64 or Base64url.';
            encoded.classList.add('is-invalid');
            decoded.value = '';
            hex.value = '';
            return;
        }
        encoded.classList.remove('is-invalid');
        const text = new TextDecoder('utf-8', {fatal: false}).decode(bytes);
        status.textContent = bytes.length + ' bytes' + (text.includes('�') ? ', not all of them are text' : '');
        decoded.value = text;
        hex.value = toHex(bytes);
    };

    const showEncoded = () => {
        const bytes = new TextEncoder().encode(decoded.value);
        encoded.classList.remove('is-invalid');
        encoded.value = encodeBase64(bytes, urlSafe.checked);
        status.textContent = bytes.length + ' bytes';
        hex.value = toHex(bytes);
    };

    encoded.addEventListener('input', showDecoded);
    decoded.addEventListener('input', showEncoded);
    urlSafe.addEventListener('change', showEncoded);
});
