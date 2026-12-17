import { type ParseKeys, useTranslation } from "@neckar-hub/typescript-react-i18n";
import { Page, PageSection, PageSectionHeading } from "../page";

export interface EntityOverviewPurePageProps extends React.PropsWithChildren {
  /**
   * Translation key of the primary heading; the auto-derived document title reads it.
   */
  title: ParseKeys;
  className?: string;
  "data-slot"?: string;
}

/**
 * Page frame of an entity overview: the translated title as primary heading, the children (typically the table) below it.
 */
export function EntityOverviewPurePage({
  title,
  children,
  className,
  "data-slot": dataSlot = "entity-overview-pure-page",
}: EntityOverviewPurePageProps): React.ReactElement {
  const { t } = useTranslation();

  return (
    <Page data-slot={dataSlot} className={className}>
      <PageSection>
        <PageSectionHeading level="primary">{t(title)}</PageSectionHeading>
        {children}
      </PageSection>
    </Page>
  );
}
