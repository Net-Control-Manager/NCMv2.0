import type { UserResponse } from '../../api';

export function describeTwoFactor({ hasAuthenticatorApp, usesEmailCodes }: UserResponse) {
  const methods = [hasAuthenticatorApp && 'App', usesEmailCodes && 'Email codes'];
  return methods.filter(Boolean).join(', ') || 'Off';
}

export function describeUserStatus({ isSuspended, isDeleted }: UserResponse) {
  const states = [isSuspended && 'Suspended', isDeleted && 'Deleted'];
  return states.filter(Boolean).join(', ') || 'Active';
}
