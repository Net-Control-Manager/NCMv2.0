import { screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import { requestSignUpLink } from '../../../api';
import { fill, press } from '../../../testing/form';
import { answer } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { SignUpPage } from './SignUpPage';

vi.mock('../../../api');

beforeEach(() => {
  vi.resetAllMocks();
  vi.mocked(requestSignUpLink).mockResolvedValue(answer(undefined));
  renderWithQueryClient(
    <MemoryRouter>
      <SignUpPage />
    </MemoryRouter>,
  );
});

test('AC8_asksOnlyForAnEmailAddress', async () => {
  expect(screen.getAllByRole('textbox')).toHaveLength(1);
  expect(document.querySelectorAll('input')).toHaveLength(1);

  await fill('Email address', 'new@example.com');
  press(/Send link/);

  expect(await screen.findByRole('heading', { name: 'Check your email' })).toBeInTheDocument();
  expect(screen.getByText(/new@example\.com/)).toBeInTheDocument();
  expect(requestSignUpLink).toHaveBeenCalledWith({ body: { email: 'new@example.com' } });
});

test('AC20_theVisitorCanAskAgainWithTheSameAddress', async () => {
  await fill('Email address', 'new@example.com');
  press(/Send link/);
  await screen.findByRole('heading', { name: 'Check your email' });

  press('Ask again');

  expect(await screen.findByLabelText('Email address')).toHaveValue('new@example.com');
});

test('AC8_refusesWhatIsNotAnAddress', async () => {
  await fill('Email address', 'not an address');

  press(/Send link/);

  expect(await screen.findByText('Enter your email address.')).toBeInTheDocument();
  expect(requestSignUpLink).not.toHaveBeenCalled();
});
