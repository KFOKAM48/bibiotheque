import { useCallback, useEffect, useState } from 'react';
import toast from 'react-hot-toast';
import { ReservationForm } from '../components/reservations/ReservationForm';
import { ReservationList } from '../components/reservations/ReservationList';
import type { Book, Reservation, ReservationStatut, User } from '../models/types';
import { authService } from '../services/authService';
import { booksService } from '../services/booksService';
import { reservationService } from '../services/reservationService';
import { usersService } from '../services/usersService';

const STATUTS: ReservationStatut[] = ['TOUS', 'EN_ATTENTE', 'DISPONIBLE', 'ANNULEE', 'EXPIREE', 'HONOREE'];

export function Reservations() {
  const [currentUser] = useState<User | null>(() => authService.getUser());
  const [isAdmin] = useState(() => authService.hasRole('Admin'));
  const [reservations, setReservations] = useState<Reservation[]>([]);
  const [books, setBooks] = useState<Book[]>([]);
  const [users, setUsers] = useState<User[]>([]);
  const [loading, setLoading] = useState(true);
  const [creating, setCreating] = useState(false);
  const [filtre, setFiltre] = useState<ReservationStatut>('TOUS');
  const [selectedBook, setSelectedBook] = useState<number | ''>('');
  const [selectedUser, setSelectedUser] = useState<number | ''>(isAdmin ? '' : currentUser?.userId ?? '');
  const [loadError, setLoadError] = useState('');
  const [formError, setFormError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setLoadError('');
    try {
      const userPromise = isAdmin ? usersService.getAll() : Promise.resolve(currentUser ? [currentUser] : []);
      const [reservationData, bookData, userData] = await Promise.all([
        reservationService.getAll(filtre === 'TOUS' ? undefined : filtre),
        booksService.getAll(),
        userPromise,
      ]);
      setReservations(reservationData);
      setBooks(bookData);
      setUsers(userData);
    } catch (error: any) {
      setReservations([]);
      setLoadError(error.response?.data?.message
        || 'Serveur injoignable. Vérifiez que le backend est démarré.');
    } finally {
      setLoading(false);
    }
  }, [currentUser, filtre, isAdmin]);

  useEffect(() => {
    load();
  }, [load]);

  const handleCreate = async () => {
    if (!selectedBook || !selectedUser) return;
    setCreating(true);
    setFormError('');
    try {
      await reservationService.create({ livreId: Number(selectedBook), adherentId: Number(selectedUser) });
      toast.success('Réservation créée !');
      setSelectedBook('');
      setSelectedUser(isAdmin ? '' : currentUser?.userId ?? '');
      await load();
    } catch (error: any) {
      setFormError(error.response?.data?.message || 'Impossible de créer la réservation.');
    } finally {
      setCreating(false);
    }
  };

  const handleCancel = async (id: number) => {
    if (!confirm('Voulez-vous vraiment annuler cette réservation ?')) return;
    try {
      await reservationService.cancel(id);
      toast.success('Réservation annulée');
      await load();
    } catch (error: any) {
      toast.error(error.response?.data?.message || 'Impossible d’annuler la réservation.');
    }
  };

  const handleDisponible = async (id: number) => {
    try {
      await reservationService.markDisponible(id);
      toast.success('Réservation passée à DISPONIBLE');
      await load();
    } catch (error: any) {
      toast.error(error.response?.data?.message || 'Transition impossible.');
    }
  };

  const handleHonorer = async (id: number) => {
    try {
      await reservationService.markHonoree(id);
      toast.success('Réservation honorée');
      await load();
    } catch (error: any) {
      toast.error(error.response?.data?.message || 'Transition impossible.');
    }
  };

  return (
    <div className="max-w-6xl mx-auto p-6 space-y-6">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-bold text-white">📋 Gestion des réservations</h1>
        <button onClick={load} className="px-4 py-2 text-sm bg-gray-700 hover:bg-gray-600 text-gray-300 rounded-lg">
          🔄 Rafraîchir
        </button>
      </div>

      <ReservationForm
        books={books}
        users={users}
        selectedBook={selectedBook}
        selectedUser={selectedUser}
        creating={creating}
        onBookChange={setSelectedBook}
        onUserChange={setSelectedUser}
        onSubmit={handleCreate}
      />

      {formError && (
        <div className="bg-red-500/10 border border-red-500/30 rounded-lg p-4 text-red-400">
          ⚠️ {formError}
        </div>
      )}

      <div className="flex items-center gap-3">
        <span className="text-sm text-gray-400 font-medium">Filtrer :</span>
        <div className="flex flex-wrap gap-1 bg-gray-800 rounded-lg p-1 border border-gray-700">
          {STATUTS.map((statut) => (
            <button
              key={statut}
              onClick={() => setFiltre(statut)}
              className={`px-3 py-1.5 text-xs font-medium rounded-md ${
                filtre === statut ? 'bg-blue-600 text-white' : 'text-gray-400 hover:text-white hover:bg-gray-700'
              }`}
            >
              {statut}
            </button>
          ))}
        </div>
      </div>

      <ReservationList
        reservations={reservations}
        loading={loading}
        error={loadError}
        canManageStatuses={isAdmin}
        onRetry={load}
        onCancel={handleCancel}
        onDisponible={handleDisponible}
        onHonorer={handleHonorer}
      />
    </div>
  );
}
