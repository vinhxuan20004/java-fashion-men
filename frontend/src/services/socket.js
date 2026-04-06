import { io } from 'socket.io-client';
const SOCKET_URL = import.meta.env.VITE_SOCKET_URL || 'http://localhost:8085';

const socket = io(SOCKET_URL, {
  autoConnect: true,
});

export default socket;
