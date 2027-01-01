import { act, renderHook } from '@testing-library/react';
import { type ReactNode, StrictMode } from 'react';
import { createMemoryRouter, type InitialEntry, RouterProvider } from 'react-router';
import { expect, test } from 'vitest';
import { useDialogAddress } from './useDialogAddress';

const PAGE = '/nets/sample';

/** The dialog "announce" on a page that was opened from the home page. */
function openPage(entry: InitialEntry = PAGE) {
  let router: ReturnType<typeof createMemoryRouter> | undefined;
  const { result } = renderHook(() => useDialogAddress('announce'), {
    wrapper: ({ children }: { children: ReactNode }) => {
      router ??= createMemoryRouter([{ path: '*', element: children }], {
        initialEntries: ['/', entry],
      });
      return (
        <StrictMode>
          <RouterProvider router={router} />
        </StrictMode>
      );
    },
  });
  const address = () => {
    const { pathname, search, hash } = router?.state.location ?? {};
    return [pathname, search, hash].join('');
  };
  const goBack = () => act(async () => router?.navigate(-1));
  return { dialog: result, address, goBack };
}

test('AC6_openingAddsTheNameAndKeepsTheRestOfTheAddress', () => {
  const { dialog, address } = openPage(`${PAGE}?compact&size=2#timeline`);
  expect(dialog.current.isOpen).toBe(false);

  act(() => {
    dialog.current.open();
  });

  expect(dialog.current.isOpen).toBe(true);
  expect(address()).toBe(`${PAGE}?compact&size=2&announce#timeline`);
});

test('AC6_backClosesTheDialogAndStaysOnThePage', async () => {
  const { dialog, address, goBack } = openPage(`${PAGE}#timeline`);
  act(() => {
    dialog.current.open();
  });

  await goBack();

  expect(dialog.current.isOpen).toBe(false);
  expect(address()).toBe(`${PAGE}#timeline`);
});

test('AC6_closingADialogThatNcmOpenedGoesBackOneEntryOnly', async () => {
  const { dialog, address, goBack } = openPage(`${PAGE}#timeline`);
  act(() => {
    dialog.current.open();
  });

  await act(async () => {
    dialog.current.close();
    dialog.current.close();
    await Promise.resolve();
  });

  expect(dialog.current.isOpen).toBe(false);
  expect(address()).toBe(`${PAGE}#timeline`);
  await goBack();
  expect(address()).toBe('/');
});

test('AC6_aDialogOpensByItsAddressAndClosingItStaysOnThePage', async () => {
  const { dialog, address, goBack } = openPage(`${PAGE}?compact&announce#timeline`);
  expect(dialog.current.isOpen).toBe(true);

  act(() => {
    dialog.current.close();
  });

  expect(dialog.current.isOpen).toBe(false);
  expect(address()).toBe(`${PAGE}?compact#timeline`);
  await goBack();
  expect(address()).toBe('/');
});

test('AC6_openingAnOpenDialogAddsNothing', async () => {
  const { dialog, address, goBack } = openPage(`${PAGE}?announce`);

  act(() => {
    dialog.current.open();
  });

  expect(address()).toBe(`${PAGE}?announce`);
  await goBack();
  expect(address()).toBe('/');
});

test('AC6_openingTwiceAtOnceAddsOneEntryOnly', async () => {
  const { dialog, address, goBack } = openPage();

  act(() => {
    dialog.current.open();
    dialog.current.open();
  });

  expect(address()).toBe(`${PAGE}?announce`);
  await goBack();
  expect(address()).toBe(PAGE);
  act(() => {
    dialog.current.open();
  });
  expect(dialog.current.isOpen).toBe(true);
});

test('AC6_aDialogThatThePageDoesNotHaveDoesNotBlockAnother', async () => {
  const { dialog, address, goBack } = openPage(`${PAGE}?compact&edit#timeline`);

  act(() => {
    dialog.current.open();
  });

  expect(dialog.current.isOpen).toBe(true);
  expect(address()).toBe(`${PAGE}?compact&announce#timeline`);
  await goBack();
  expect(address()).toBe(`${PAGE}?compact&edit#timeline`);
});

test.each(['?announcement', '?edit', '?page=announce', ''])(
  'AC6_theAddress "%s" does not open the dialog',
  (search) => {
    const { dialog, address } = openPage(`${PAGE}${search}`);

    expect(dialog.current.isOpen).toBe(false);
    act(() => {
      dialog.current.close();
    });
    expect(address()).toBe(`${PAGE}${search}`);
  },
);
