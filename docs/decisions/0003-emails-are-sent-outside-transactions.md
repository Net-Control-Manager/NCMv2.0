# 0003 — Emails are sent outside database transactions

**Date:** 2026-12-28  **Status:** accepted (owner)  **Built in:** A1.3, T7

## Context
Sending an email writes to the email log and calls SMTP2Go over HTTP. If the caller has a database transaction open:
- a rollback in the caller also erases the log of an email that was sent, or that failed;
- an email can go out for something that is then rolled back, such as a confirmation link for an account that doesn't exist;
- a database connection stays in use for as long as SMTP2Go takes to answer, up to two minutes.

## Decision
`EmailService` is marked `@Transactional(propagation = Propagation.NEVER)`. Calling it inside a transaction throws `IllegalTransactionStateException` before anything is logged or sent.

## How to send an email from a feature
Commit first, then send. Put the database work in a `@Transactional` method of one service, and call it from a method **without** `@Transactional` in another service, which sends afterwards:
```java
// UserSignupService: no @Transactional on the class or this method
public UserResponse signUp(SignUpRequest request) {
  UserResponse user = userAccountService.createUser(request); // @Transactional: committed on return
  emailService.sendEmailTemplate(detailsFor(user), CONFIRMATION_TEMPLATE, valuesFor(user));
  return user;
}
```
- The transactional method must be in **another** service. Spring ignores `@Transactional` on a call within the same class.
- A failed send throws `ExternalServiceException` after the data is already saved. Each feature's spec must say what happens then, e.g. the user can ask for the email again.
- `@TransactionalEventListener(phase = AFTER_COMMIT)` and `afterCommit()` callbacks don't work on their own: Spring still counts the transaction as active there, so the send is refused (checked 2026-12-28).
- A test class that sends email can't be `@Transactional`.

## Don't
Don't "fix" the exception by changing the propagation, catching it, or adding `REQUIRES_NEW` or `NOT_SUPPORTED` around the send. The exception means the caller is sending too early.
