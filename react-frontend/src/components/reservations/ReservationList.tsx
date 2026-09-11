import type { Reservation } from '../../models/types';
import { TableSkeleton } from '../ui/Skeleton';

const STATUT_COLORS: Record<string, string> = {
  EN_ATTENTE: 'bg-yellow-500/20 text-yellow-400 border-yellow-500/30',
  DISPONIBLE: 'bg-green-500/20 text-green-400 border-green-500/30',
  ANNULEE: 'bg-gray-500/20 text-gray-400 border-gray-500/30',
  EXPIREE: 'bg-red-500/20 text-red-400 border-red-500/30',
  HONOREE: 'bg-blue-500/20 text-blue-400 border-blue-500/30',
};

interface Props {
  reservations: Reservation[];
  loading: boolean;
  error: string;
  canManageStatuses: boolean;
  onRetry: () => void;
  onCancel: (id: number) => void;
  onDisponible: (id: number) => void;
  onHonorer: (id: number) => void;
}

export function ReservationList({
  reservations,
  loading,
  error,
  canManageStatuses,
  onRetry,
  onCancel,
  onDisponible,
  onHonorer,
}: Props) {
  if (loading) return <TableSkeleton rows={5} cols={6} />;

  if (error) {
    return (
      <div className="bg-red-500/10 border border-red-500/30 rounded-xl p-8 text-center">
        <p className="text-red-400">⚠️ {error}</p>
        <button onClick={onRetry} className="mt-4 px-4 py-2 bg-red-600 hover:bg-red-700 text-white rounded-lg">
          Réessayer
        </button>
      </div>
    );
  }

  if (reservations.length === 0) {
    return (
      <div className="bg-gray-800/50 border border-gray-700 rounded-xl p-12 text-center">
        <span className="text-4xl">📭</span>
        <p className="text-gray-400 mt-3">Aucune réservation</p>
      </div>
    );
  }

  return (
    <div className="bg-gray-800 rounded-xl border border-gray-700 overflow-hidden">
      <table className="w-full">
        <thead>
          <tr className="bg-gray-900/50">
            <th className="px-4 py-3 text-left text-xs font-medium text-gray-400 uppercase">Livre</th>
            <th className="px-4 py-3 text-left text-xs font-medium text-gray-400 uppercase">Adhérent</th>
            <th className="px-4 py-3 text-left text-xs font-medium text-gray-400 uppercase">Statut</th>
            <th className="px-4 py-3 text-left text-xs font-medium text-gray-400 uppercase">Réservé le</th>
            <th className="px-4 py-3 text-left text-xs font-medium text-gray-400 uppercase">Expire le</th>
            <th className="px-4 py-3 text-right text-xs font-medium text-gray-400 uppercase">Action</th>
          </tr>
        </thead>
        <tbody className="divide-y divide-gray-700/50">
          {reservations.map((reservation) => (
            <tr key={reservation.reservationId} className="hover:bg-gray-700/30 transition-colors">
              <td className="px-4 py-3 text-white font-medium">{reservation.livreName}</td>
              <td className="px-4 py-3 text-gray-300">{reservation.adherentName}</td>
              <td className="px-4 py-3">
                <span className={`inline-flex px-2.5 py-1 text-xs font-medium rounded-full border ${STATUT_COLORS[reservation.statut]}`}>
                  {reservation.statut}
                </span>
              </td>
              <td className="px-4 py-3 text-gray-400 text-sm">{reservation.dateReservation}</td>
              <td className="px-4 py-3 text-gray-400 text-sm">{reservation.dateExpiration}</td>
              <td className="px-4 py-3 text-right space-x-2">
                {canManageStatuses && reservation.statut === 'EN_ATTENTE' && (
                  <button onClick={() => onDisponible(reservation.reservationId)} className="px-3 py-1.5 text-xs bg-green-600/20 hover:bg-green-600/40 text-green-400 border border-green-500/30 rounded-md">
                    Marquer disponible
                  </button>
                )}
                {canManageStatuses && reservation.statut === 'DISPONIBLE' && (
                  <button onClick={() => onHonorer(reservation.reservationId)} className="px-3 py-1.5 text-xs bg-blue-600/20 hover:bg-blue-600/40 text-blue-400 border border-blue-500/30 rounded-md">
                    Honorer
                  </button>
                )}
                {(reservation.statut === 'EN_ATTENTE' || reservation.statut === 'DISPONIBLE') && (
                  <button onClick={() => onCancel(reservation.reservationId)} className="px-3 py-1.5 text-xs bg-red-600/20 hover:bg-red-600/40 text-red-400 border border-red-500/30 rounded-md">
                    Annuler
                  </button>
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
