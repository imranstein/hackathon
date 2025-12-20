export const reasonCodeOptions = [
    { value: 'DQ_MISSING_BANK_STATEMENT', label: 'Missing bank statement' },
    { value: 'VER_KYC_VERIFIED', label: 'KYC verified' },
    { value: 'VER_INCOME_VERIFIED', label: 'Income verified' },
    { value: 'BNK_SAVINGS_BUFFER_CONFIRMED', label: 'Savings buffer confirmed' },
    { value: 'MANUAL_REVIEW_COMPLETED', label: 'Manual review completed' },
    { value: 'POLICY_OVERRIDE_APPROVED', label: 'Policy override approved' }
];

export function buildEvidence ( reasonCode )
{
    if ( reasonCode === 'VER_KYC_VERIFIED' )
    {
        return {
            verification_method: 'NATIONAL_ID',
            verified_at: new Date().toISOString(),
            verifier_role: 'AGENT'
        };
    }
    if ( reasonCode === 'VER_INCOME_VERIFIED' )
    {
        return {
            evidence_type: 'BANK_STATEMENT',
            window_days: 90,
            verified_at: new Date().toISOString()
        };
    }
    if ( reasonCode === 'BNK_SAVINGS_BUFFER_CONFIRMED' )
    {
        return {
            average_balance: 12000,
            currency: 'ETB',
            window_days: 90
        };
    }
    if ( reasonCode === 'MANUAL_REVIEW_COMPLETED' || reasonCode === 'POLICY_OVERRIDE_APPROVED' )
    {
        return {
            reviewed_by: 'agent_demo_001',
            review_date: new Date().toISOString()
        };
    }
    return {
        missing_period_days: 30,
        source: 'BANK_PDF'
    };
}
