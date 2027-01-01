import { z } from 'zod';
import { type AdminResponse, changeAdmin } from '../api';
import { phoneNumberRule } from '../lib/formRules';
import { useAdminAction } from './useAdminAction';

export const adminDetailsSchema = z.object({
  firstName: z.string().trim().min(1, 'Enter the first name.'),
  lastName: z.string().trim().min(1, 'Enter the last name.'),
  phoneNumber: phoneNumberRule,
});

export type AdminDetails = z.infer<typeof adminDetailsSchema>;

/** What a form for these details starts with. */
export function detailsOf({ firstName, lastName, phoneNumber }: AdminResponse): AdminDetails {
  return {
    firstName: firstName ?? '',
    lastName: lastName ?? '',
    phoneNumber: phoneNumber ?? '',
  };
}

/** Changes the name and phone number of an Admin. */
export function useChangeAdminDetails() {
  return useAdminAction(({ id, details }: { id: string; details: AdminDetails }) =>
    changeAdmin({
      path: { id },
      // The API removes the number if there is none in the request.
      body: { ...details, phoneNumber: details.phoneNumber || undefined },
    }),
  );
}
