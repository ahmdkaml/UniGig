import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { MyWorkComponent } from './my-work.component';
import { GigService } from '../../../core/services/gig.service';
import { MyWorkGigResponse, PageResponse } from '../../../core/models/gig.models';

describe('MyWorkComponent', () => {
  let fixture: ComponentFixture<MyWorkComponent>;
  let component: MyWorkComponent;
  let gigServiceSpy: jasmine.SpyObj<GigService>;

  const mockPage: PageResponse<MyWorkGigResponse> = {
    content: [
      {
        id: 1,
        title: 'Task In Progress',
        clientName: 'Client A',
        budget: 100,
        status: 'IN_PROGRESS',
        lastStatusChangeAt: '2026-12-10T10:00:00Z',
      },
      {
        id: 2,
        title: 'Task Delivered',
        clientName: 'Client B',
        budget: 200,
        status: 'DELIVERED',
        lastStatusChangeAt: '2026-12-11T10:00:00Z',
      },
    ],
    totalElements: 2,
    totalPages: 1,
    size: 10,
    number: 0,
    first: true,
    last: true,
    empty: false,
  };

  beforeEach(async () => {
    gigServiceSpy = jasmine.createSpyObj('GigService', ['getMyWork', 'deliverWork']);
    gigServiceSpy.getMyWork.and.returnValue(of(mockPage));
    gigServiceSpy.deliverWork.and.returnValue(of(void 0));

    await TestBed.configureTestingModule({
      imports: [MyWorkComponent],
      providers: [provideRouter([]), { provide: GigService, useValue: gigServiceSpy }],
    }).compileComponents();

    fixture = TestBed.createComponent(MyWorkComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('renders Deliver work for IN_PROGRESS and Waiting for client review for DELIVERED', () => {
    const compiled: HTMLElement = fixture.nativeElement;
    expect(compiled.textContent).toContain('Deliver work');
    expect(compiled.textContent).toContain('Waiting for client review');
  });

  it('switches to finished tab and requests finished gigs', () => {
    gigServiceSpy.getMyWork.and.returnValue(of({ ...mockPage, content: [], empty: true, totalElements: 0 }));
    component.switchTab('finished');
    fixture.detectChanges();

    expect(gigServiceSpy.getMyWork).toHaveBeenCalledWith('finished', 0);
    expect(fixture.nativeElement.textContent).toContain('No finished gigs found.');
  });
});
