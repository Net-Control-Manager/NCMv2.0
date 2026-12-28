import { Dialog } from '../../../components/Dialog';
import { SecondFactorChoice } from '../../../components/SecondFactorChoice';

interface RecentCodeDialogProps {
  isOpen: boolean;
  onAnswer: (isEntered: boolean) => void;
}

export function RecentCodeDialog({ isOpen, onAnswer }: RecentCodeDialogProps) {
  return (
    <Dialog
      title="Confirm it's you"
      description="Your last code is more than 10 minutes old. Your change is saved as soon as you enter a new one."
      isOpen={isOpen}
      onClose={() => {
        onAnswer(false);
      }}
    >
      <SecondFactorChoice
        onAccepted={() => {
          onAnswer(true);
        }}
      />
    </Dialog>
  );
}
