import type { Book, User } from '../../models/types';
import { Tooltip } from '../ui/Tooltip';

interface Props {
  books: Book[];
  users: User[];
  selectedBook: number | '';
  selectedUser: number | '';
  creating: boolean;
  onBookChange: (bookId: number | '') => void;
  onUserChange: (userId: number | '') => void;
  onSubmit: () => void;
}

export function ReservationForm({
  books,
  users,
  selectedBook,
  selectedUser,
  creating,
  onBookChange,
  onUserChange,
  onSubmit,
}: Props) {
  const formValid = selectedBook !== '' && selectedUser !== '';

  return (
    <div className="bg-gray-800 rounded-xl p-6 border border-gray-700">
      <h2 className="text-lg font-semibold text-white mb-4">➕ Nouvelle réservation</h2>
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4 items-end">
        <div>
          <label className="block text-sm text-gray-400 mb-1">Livre indisponible</label>
          <select
            value={selectedBook}
            onChange={(event) => onBookChange(event.target.value ? Number(event.target.value) : '')}
            className="w-full px-4 py-2.5 bg-gray-700 border border-gray-600 rounded-lg text-white focus:ring-2 focus:ring-blue-500 transition-all"
          >
            <option value="">— Choisir un livre —</option>
            {books.map((book) => (
              <option key={book.bookId} value={book.bookId}>
                {book.bookName} ({book.noOfCopies} ex.) {book.disponible ? '✅' : '🔒'}
              </option>
            ))}
          </select>
        </div>
        <div>
          <label className="block text-sm text-gray-400 mb-1">Adhérent</label>
          <select
            value={selectedUser}
            onChange={(event) => onUserChange(event.target.value ? Number(event.target.value) : '')}
            className="w-full px-4 py-2.5 bg-gray-700 border border-gray-600 rounded-lg text-white focus:ring-2 focus:ring-blue-500 transition-all"
          >
            <option value="">— Choisir un adhérent —</option>
            {users.filter((user) => user.role?.some((role) => role.roleName === 'User')).map((user) => (
              <option key={user.userId} value={user.userId}>
                {user.name} ({user.username})
              </option>
            ))}
          </select>
        </div>
        <Tooltip content={!formValid ? 'Sélectionnez un livre et un adhérent' : 'Créer la réservation'}>
          <button
            onClick={onSubmit}
            disabled={!formValid || creating}
            className="w-full py-2.5 bg-blue-600 hover:bg-blue-700 disabled:bg-gray-600 disabled:cursor-not-allowed text-white font-medium rounded-lg transition-colors flex items-center justify-center gap-2"
          >
            {creating && <span className="animate-spin inline-block w-4 h-4 border-2 border-white border-t-transparent rounded-full" />}
            {creating ? 'Création...' : 'Réserver'}
          </button>
        </Tooltip>
      </div>
    </div>
  );
}
