import { nowMockedValue } from "@neckar-hub/typescript-react-utils/providers";
import type { Meta, StoryObj } from "@storybook/react-vite";
import { RelativeDateTime } from "./RelativeDateTime";

const meta = {
  title: "Data display / RelativeDateTime",
  component: RelativeDateTime,
} satisfies Meta;

export default meta;

const millisPerDay = 24 * 60 * 60 * 1000;

function daysFromNow(days: number): Date {
  return new Date(nowMockedValue.getTime() + days * millisPerDay);
}

export const States: StoryObj = {
  render: () => (
    <div className="space-y-4">
      <div>
        <pre>{`date: 10 days ago, staleAfter={{ days: 30 }}`}</pre>
        <RelativeDateTime date={daysFromNow(-10)} staleAfter={{ days: 30 }} />
      </div>
      <div>
        <pre>{`date: 40 days ago, staleAfter={{ days: 30 }}`}</pre>
        <RelativeDateTime date={daysFromNow(-40)} staleAfter={{ days: 30 }} />
      </div>
      <div>
        <pre>{`date: in 3 days, staleAfter={{ days: 30 }}`}</pre>
        <RelativeDateTime date={daysFromNow(3)} staleAfter={{ days: 30 }} />
      </div>
      <div>
        <pre>{`date={null}`}</pre>
        <RelativeDateTime date={null} />
      </div>
    </div>
  ),
};
