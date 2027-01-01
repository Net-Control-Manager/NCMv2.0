import { useWatch } from 'react-hook-form';
import { typeStationLocation } from '../../../api';
import { CheckboxField } from '../../../components/CheckboxField';
import { Dialog } from '../../../components/Dialog';
import { Form } from '../../../components/Form';
import { RecentLoginDialog } from '../../../components/RecentLoginDialog';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { useStationAction } from '../hooks/useStationAction';
import type { StationActionProps } from '../stationActionProps';
import {
  locationText,
  NO_LOCATION,
  type TypedLocation,
  typedLocationSchema,
} from '../typedLocation';
import { LocationField } from './LocationField';

interface TypeLocationDialogProps extends StationActionProps {
  onClose: () => void;
}

/** Takes a location in any form that NCM can convert (specs A2.4 AC9, A2.7 AC16). */
export function TypeLocationDialog({ station, onDone, onClose }: TypeLocationDialogProps) {
  const form = useSchemaForm(typedLocationSchema, NO_LOCATION);
  const isCrossing = useWatch({ control: form.control, name: 'isCrossing' });
  const { mutateAsync, recentLoginDialog } = useStationAction((location: string) =>
    typeStationLocation({
      path: { id: Number(station.id) },
      body: { location, version: station.version },
    }),
  );

  async function save(typed: TypedLocation) {
    if (await mutateAsync(locationText(typed))) onDone(`${station.callsign} has a new location.`);
  }

  return (
    <>
      <Dialog
        title="Type a location"
        description={`${station.callsign} keeps it until the address on its FCC license changes.`}
        isOpen
        onClose={onClose}
      >
        <Form form={form} onSubmit={save} submitLabel="Save location">
          {isCrossing ? (
            <>
              <LocationField name="street" label="Street" />
              <LocationField name="crossingStreet" label="Crossing street" />
              <LocationField name="city" label="City and state" />
            </>
          ) : (
            <LocationField
              name="location"
              label="Location"
              hint="Coordinates, a grid square, a what3words address, or a street address in the US."
            />
          )}
          <CheckboxField name="isCrossing" label="Two streets that cross" />
        </Form>
      </Dialog>
      <RecentLoginDialog {...recentLoginDialog} />
    </>
  );
}
