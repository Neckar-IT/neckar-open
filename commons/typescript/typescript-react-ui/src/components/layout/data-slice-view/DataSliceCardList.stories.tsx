import { QueryStatus, type QueryResult } from "@neckar-hub/typescript-react-query";
import type { Meta, StoryObj } from "@storybook/react-vite";
import type { ReactNode } from "react";
import { ListEntryCard } from "../list-entry-card";
import { DataSliceCardList, type DataSliceCardListProps } from "./DataSliceCardList";
import type { TableResponse } from "./DataSliceTable";

interface Contraption {
  id: string;
  name: string;
  inventor: string;
}

const contraptions: Contraption[] = [
  { id: "1", name: "Flux Capacitor", inventor: "Emmett Brown" },
  { id: "2", name: "Mr. Fusion", inventor: "Emmett Brown" },
  { id: "3", name: "Hoverboard", inventor: "Mattel" },
];

function goodQuery(data: Contraption[], totalElementsCount: number): QueryResult<TableResponse<Contraption, unknown>> {
  return {
    status: QueryStatus.Success,
    response: {
      type: "good",
      data,
      paginationInfo: {
        pageIndex: 0,
        pageSize: 3,
        pageCount: Math.ceil(totalElementsCount / 3),
        filteredElementsCount: totalElementsCount,
        totalElementsCount,
      },
    },
    meta: undefined,
    queryKey: ["contraptions"],
  };
}

const meta = {
  title: "Layout / DataSliceCardList",
  component: DataSliceCardList<Contraption>,
  args: {
    query: goodQuery(contraptions, 7),
    dataSliceController: { params: { pageSize: 3 }, setPagination: () => undefined },
    renderItem: (contraption: Contraption): ReactNode => (
      <ListEntryCard>
        <span className="font-medium">{contraption.name}</span>
        <span className="text-muted-foreground text-sm">{contraption.inventor}</span>
      </ListEntryCard>
    ),
    itemKey: (contraption: Contraption): string => contraption.id,
    empty: <p className="text-muted-foreground text-center">No contraptions yet.</p>,
  },
} satisfies Meta<DataSliceCardListProps<Contraption>>;

export default meta;

type Story = StoryObj<DataSliceCardListProps<Contraption>>;

export const Default: Story = {};

export const Pending: Story = {
  args: {
    query: { status: QueryStatus.Pending, response: undefined, meta: undefined, queryKey: ["contraptions"] },
  },
};

export const Empty: Story = {
  args: {
    query: goodQuery([], 0),
  },
};
