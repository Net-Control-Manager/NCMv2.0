import { Panel } from '../../../components/Panel';
import { SecondFactorChoice } from '../../../components/SecondFactorChoice';

export function SecondFactorPanel() {
  return (
    <Panel title="Enter your code" description="This is the second step of your login.">
      <SecondFactorChoice />
    </Panel>
  );
}
