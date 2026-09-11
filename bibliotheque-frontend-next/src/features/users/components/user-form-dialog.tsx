"use client";

import { useEffect } from "react";
import { Controller, useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";

import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import {
  ROLES,
  userFormSchema,
  type UserFormValues,
} from "@/features/users/types";
import { useUsersStore } from "@/features/users/store";
import { useCreateUser, useUpdateUser } from "@/features/users/hooks";

export function UserFormDialog() {
  const { formOpen, editingUser, closeForm } = useUsersStore();
  const createUser = useCreateUser();
  const updateUser = useUpdateUser();

  const isEditing = editingUser !== null;

  const {
    control,
    register,
    handleSubmit,
    reset,
    setError,
    clearErrors,
    formState: { errors },
  } = useForm<UserFormValues>({
    resolver: zodResolver(userFormSchema),
    defaultValues: { name: "", username: "", password: "", role: "User" },
  });

  useEffect(() => {
    if (formOpen) {
      reset(
        editingUser
          ? {
              name: editingUser.name,
              username: editingUser.username,
              role: editingUser.role[0]?.roleName ?? "User",
            }
          : { name: "", username: "", password: "", role: "User" },
      );
      clearErrors();
    }
  }, [formOpen, editingUser, reset, clearErrors]);

  const isPending = createUser.isPending || updateUser.isPending;

  async function onSubmit(values: UserFormValues) {
    // À la création, le mot de passe est obligatoire.
    if (!isEditing && !values.password) {
      setError("password", { type: "required", message: "Le mot de passe est obligatoire." });
      return;
    }
    if (isEditing && editingUser) {
      await updateUser.mutateAsync({
        userId: editingUser.userId,
        values: { name: values.name, username: values.username, role: values.role },
      });
    } else {
      await createUser.mutateAsync({
        name: values.name,
        username: values.username,
        password: values.password!,
        role: values.role,
      });
    }
    closeForm();
  }

  return (
    <Dialog open={formOpen} onOpenChange={(open) => !open && closeForm()}>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>
            {isEditing ? "Modifier l'utilisateur" : "Ajouter un utilisateur"}
          </DialogTitle>
          <DialogDescription>
            {isEditing
              ? "Le mot de passe ne peut pas être modifié ici."
              : "Créez un compte adhérent ou administrateur."}
          </DialogDescription>
        </DialogHeader>

        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <div className="space-y-1.5">
            <Label htmlFor="name">Nom complet</Label>
            <Input id="name" {...register("name")} />
            {errors.name && <p className="text-sm text-red-600">{errors.name.message}</p>}
          </div>

          <div className="space-y-1.5">
            <Label htmlFor="username">Identifiant</Label>
            <Input id="username" {...register("username")} autoComplete="off" />
            {errors.username && (
              <p className="text-sm text-red-600">{errors.username.message}</p>
            )}
          </div>

          {!isEditing && (
            <div className="space-y-1.5">
              <Label htmlFor="password">Mot de passe</Label>
              <Input
                id="password"
                type="password"
                {...register("password")}
                autoComplete="new-password"
              />
              {errors.password && (
                <p className="text-sm text-red-600">{errors.password.message}</p>
              )}
            </div>
          )}

          <div className="space-y-1.5">
            <Label>Rôle</Label>
            <Controller
              control={control}
              name="role"
              render={({ field }) => (
                <Select
                  value={field.value}
                  onValueChange={(value) => field.onChange(value)}
                >
                  <SelectTrigger className="w-full">
                    <SelectValue placeholder="Choisir un rôle" />
                  </SelectTrigger>
                  <SelectContent>
                    {ROLES.map((role) => (
                      <SelectItem key={role.value} value={role.value}>
                        {role.label}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              )}
            />
          </div>

          <DialogFooter>
            <Button type="button" variant="outline" onClick={closeForm} disabled={isPending}>
              Annuler
            </Button>
            <Button type="submit" disabled={isPending}>
              {isPending ? "Enregistrement…" : isEditing ? "Enregistrer" : "Créer"}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}