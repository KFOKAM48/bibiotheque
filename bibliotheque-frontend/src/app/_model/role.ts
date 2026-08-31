/**
 * Miroir de RoleResponse cote backend (GET /admin/roles).
 *
 * Les deux champs sont ceux que le serveur attend en retour lors de la creation
 * ou de la modification d'un compte : `roleId` fait foi quand il est fourni,
 * `roleName` sert de cle a defaut.
 */
export interface Role {
  roleId: number;
  roleName: string;
}

/** Libelles affiches, separes des valeurs transmises au serveur. */
export const LIBELLES_ROLE: Record<string, string> = {
  Admin: 'Administrateur',
  User: 'Adhérent',
};

/** Libelle d'un role, ou le nom brut si le backend en ajoute un nouveau. */
export function libelleRole(roleName: string | undefined | null): string {
  if (!roleName) {
    return '—';
  }
  return LIBELLES_ROLE[roleName] ?? roleName;
}
