import { nowMockedValue } from "@neckar-hub/typescript-react-utils/providers";
import { WithMemoryRouter } from "@neckar-hub/typescript-react-utils/storybook";
import type { Meta, StoryObj } from "@storybook/react-vite";
import { CheckCircle2Icon } from "lucide-react";
import { Badge } from "../../primitives/badge";
import { relativeDateTimeColumn } from "../responsive-table";
import { TwoLineCell } from "../two-line-cell";
import { type HeaderContext, type TableConfig, DataTable } from "./DataTable";
import type { StateTone } from "./stateTone";

const meta = {
  title: "Data display / Table",
  component: DataTable,
  decorators: [
    (Story) => (
      <WithMemoryRouter>
        <Story />
      </WithMemoryRouter>
    ),
  ],
  tags: ["responsive"],
} satisfies Meta;

export default meta;

/**
 * Mock Data
 */

interface Invoice {
  id: string;
  invoice: string;
  paymentStatus: string;
  totalAmount: number;
  paymentMethod: string;
}

const invoices: Invoice[] = [
  {
    id: "ovzpzS2QcR",
    invoice: "INV001",
    paymentStatus: "Paid",
    totalAmount: 250,
    paymentMethod: "Credit Card",
  },
  {
    id: "Hm4oOxWiWK",
    invoice: "INV002",
    paymentStatus: "Pending",
    totalAmount: 150,
    paymentMethod: "PayPal",
  },
  {
    id: "CydzjWA0ha",
    invoice: "INV003",
    paymentStatus: "Unpaid",
    totalAmount: 350,
    paymentMethod: "Bank Transfer",
  },
  {
    id: "oIEwxpAVAE",
    invoice: "INV004",
    paymentStatus: "Paid",
    totalAmount: 450,
    paymentMethod: "Credit Card",
  },
  {
    id: "NEMjAhulph",
    invoice: "INV005",
    paymentStatus: "Paid",
    totalAmount: 550,
    paymentMethod: "PayPal",
  },
  {
    id: "YtL9oJ4395",
    invoice: "INV006",
    paymentStatus: "Pending",
    totalAmount: 200,
    paymentMethod: "Bank Transfer",
  },
  {
    id: "xdp4wIcqJN",
    invoice: "INV007",
    paymentStatus: "Unpaid",
    totalAmount: 300,
    paymentMethod: "Credit Card",
  },
];

export const DefaultStory: StoryObj = {
  name: "Default",
  render: () => {
    const config: TableConfig<Invoice, "invoice" | "totalAmount"> = {
      rowLink: (item) => `/invoices/${item.invoice}`,
      columns: [
        {
          id: "number",
          header: "No.",
          sortBy: "invoice",
          cell: (item) => (
            <div className="flex items-center gap-2">
              <CheckCircle2Icon className="h-4 w-4" />
              <span>{item.invoice}</span>
            </div>
          ),
        },
        {
          id: "paymentStatus",
          header: "Payment Status",
          cell: (item) => item.paymentStatus,
        },
        {
          id: "paymentMethod",
          header: "Payment Method",
          cell: (item) => item.paymentMethod,
        },
        {
          id: "totalAmount",
          header: "Total Amount",
          sortBy: "totalAmount",
          sortingIconVariant: "numerical",
          cell: (item) => item.totalAmount,
        },
      ],
    };

    return (
      <DataTable
        config={config}
        data={invoices}
        sortBy="invoice"
        sortOrder="Asc"
        onSortingParamsChange={() => console.log("sorting params changed")}
      />
    );
  },
};

export const WithRenderFunctionHeaderStory: StoryObj = {
  name: "Render Function Header",
  render: () => {
    const config: TableConfig<Invoice, "invoice" | "totalAmount"> = {
      rowLink: (item) => `/invoices/${item.invoice}`,
      columns: [
        {
          id: "number",
          header: (context: HeaderContext) => {
            const isActive = context.sorting?.sortBy === context.column.sortBy;
            return <span className={isActive ? "text-primary font-bold" : ""}>No.</span>;
          },
          sortBy: "invoice",
          cell: (item) => item.invoice,
        },
        {
          id: "paymentMethod",
          header: "Payment Method",
          cell: (item) => item.paymentMethod,
        },
        {
          id: "totalAmount",
          header: "Total Amount",
          sortBy: "totalAmount",
          sortingIconVariant: "numerical",
          cell: (item) => item.totalAmount,
        },
      ],
    };

    return (
      <DataTable
        config={config}
        data={invoices}
        sortBy="invoice"
        sortOrder="Asc"
        onSortingParamsChange={() => console.log("sorting params changed")}
      />
    );
  },
};

interface Customer {
  id: string;
  email: string;
  orderDate: string;
  note: string;
}

const customers: Customer[] = [
  {
    id: "c1",
    email: "playwright+1777746285416@example.test",
    orderDate: "03.05.2026",
    note: "Erstbestellung",
  },
  {
    id: "c2",
    email: "playwright+1777746285417@example.test",
    orderDate: "02.05.2026",
    note: "Express",
  },
  {
    id: "c3",
    email: "max.mustermann@example.com",
    orderDate: "01.05.2026",
    note: "Stammkunde",
  },
];

/**
 * Demonstrates that body cell content cannot overflow into neighbouring columns even when
 * a single cell holds an unbroken value wider than its column (#1723). The long email
 * column is clipped at its column boundary so the date column to its right stays at its
 * configured position — visually aligned with the date header.
 */
export const LongContentStory: StoryObj = {
  name: "Long Content Alignment",
  render: () => {
    const config: TableConfig<Customer, "email" | "orderDate"> = {
      columns: [
        {
          id: "email",
          header: "E-Mail",
          sortBy: "email",
          relativeWidth: 2,
          cell: (item) => item.email,
        },
        {
          id: "orderDate",
          header: "Bestelldatum",
          sortBy: "orderDate",
          relativeWidth: 1,
          cell: (item) => item.orderDate,
        },
        {
          id: "note",
          header: "Notiz",
          relativeWidth: 1,
          cell: (item) => item.note,
        },
      ],
    };

    return (
      <div className="max-w-2xl">
        <DataTable
          config={config}
          data={customers}
          sortBy="orderDate"
          sortOrder="Asc"
          onSortingParamsChange={() => console.log("sorting params changed")}
        />
      </div>
    );
  },
};

export const WithCustomColumnWidthsStory: StoryObj = {
  name: "With Custom Widths",
  render: () => {
    const config: TableConfig<Invoice, "invoice" | "totalAmount"> = {
      rowLink: (item) => `/invoices/${item.invoice}`,
      columns: [
        {
          id: "number",
          header: "No.",
          sortBy: "invoice",
          relativeWidth: 2,
          cell: (item) => (
            <div className="flex items-center gap-2">
              <CheckCircle2Icon className="h-4 w-4" />
              <span>{item.invoice}</span>
            </div>
          ),
        },
        {
          id: "paymentStatus",
          header: "Payment Status",
          relativeWidth: 1,
          cell: (item) => item.paymentStatus,
        },
        {
          id: "paymentMethod",
          header: "Payment Method",
          cell: (item) => item.paymentMethod,
        },
        {
          id: "totalAmount",
          header: "Total Amount",
          fixedWidth: "150px",
          sortBy: "totalAmount",
          sortingIconVariant: "numerical",
          cell: (item) => item.totalAmount,
        },
      ],
    };

    return (
      <DataTable
        config={config}
        data={invoices}
        sortBy="invoice"
        sortOrder="Asc"
        onSortingParamsChange={() => console.log("sorting params changed")}
      />
    );
  },
};

interface Book {
  id: string;
  title: string;
  author: string;
  publicationStatus: string;
}

const books: Book[] = [
  {
    id: "b1",
    title: "Die unendliche Geschichte einer sehr langen Titelzeile",
    author: "Michael Ende",
    publicationStatus: "Veröffentlicht",
  },
  { id: "b2", title: "Momo", author: "Michael Ende", publicationStatus: "In Vorbereitung" },
  { id: "b3", title: "Jim Knopf", author: "Michael Ende", publicationStatus: "Vergriffen" },
];

/**
 * The status column sets `fitContent` and grows to its widest badge, while the title column next to it clips its long
 * value at the column boundary. The narrow container gives each of the evenly shared columns less width than
 * „In Vorbereitung" needs. `tests/playwright/data-table-badge-column.test.ts` measures both columns.
 */
function BookTable({ withRowLink }: { withRowLink: boolean }): React.ReactElement {
  const config: TableConfig<Book> = {
    rowLink: withRowLink ? (item) => `/books/${item.id}` : undefined,
    columns: [
      { id: "title", header: "Titel", cell: (item) => item.title },
      { id: "author", header: "Autor", cell: (item) => item.author },
      { id: "year", header: "Jahr", cell: () => "1979" },
      { id: "isbn", header: "ISBN", cell: () => "978-3-522-17684-8" },
      { id: "publicationStatus", header: "Publikation", fitContent: true, cell: (item) => <Badge>{item.publicationStatus}</Badge> },
      { id: "orders", header: "Bestellungen", cell: () => "12" },
      { id: "reviews", header: "Rezensionen", cell: () => "4" },
      { id: "actions", fixedWidth: "72px", cell: () => "…" },
    ],
  };
  return (
    <div className="w-[640px]" data-testid="book-table-container">
      <DataTable config={config} data={books} />
    </div>
  );
}

export const BadgeColumnStory: StoryObj = {
  name: "Badge Column",
  render: () => <BookTable withRowLink={false} />,
};

export const BadgeColumnWithRowLinkStory: StoryObj = {
  name: "Badge Column With Row Link",
  render: () => <BookTable withRowLink />,
};

interface Deployment {
  id: string;
  module: string;
  path: string;
  tone: StateTone;
  lastSuccess: Date;
}

const millisPerDay = 24 * 60 * 60 * 1000;

const deployments: Deployment[] = (["neutral", "success", "warning", "error", "critical", "unknown"] as const).map((tone, index) => ({
  id: tone,
  module: `${tone}-ui`,
  path: `internal/open/commons/${tone}`,
  tone,
  lastSuccess: new Date(nowMockedValue.getTime() - index * 10 * millisPerDay),
}));

const rowTonesConfig: TableConfig<Deployment> = {
  rowTone: (deployment) => deployment.tone,
  columns: [
    {
      id: "module",
      header: "Module",
      relativeWidth: 2,
      cell: (deployment) => <TwoLineCell primary={deployment.module} secondary={deployment.path} />,
    },
    { id: "tone", header: "Tone", cell: (deployment) => deployment.tone },
    relativeDateTimeColumn<Deployment, never>({
      id: "lastSuccess",
      header: "Last success",
      accessor: (deployment) => deployment.lastSuccess,
      staleAfter: { days: 30 },
    }),
  ],
};

export const RowTonesStory: StoryObj = {
  name: "Row Tones",
  render: () => <DataTable config={rowTonesConfig} data={deployments} />,
};

export const RowTonesWithRowLinkStory: StoryObj = {
  name: "Row Tones With Row Link",
  render: () => <DataTable config={{ ...rowTonesConfig, rowLink: (deployment) => `/deployments/${deployment.id}` }} data={deployments} />,
};
